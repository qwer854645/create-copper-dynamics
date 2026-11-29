package dev.ccd.content;

import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.SidedFilteringBehaviour;
import dev.ccd.logistics.FluidAccess;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public final class FluidAccessBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, TransformableBlockEntity {
    public SidedFilteringBehaviour filters;
    // Create loads the old NBT into the already rotated block before calling transform.
    // The native sided behaviour ignores entries outside the new axis, so retain them until then.
    private CompoundTag loadedFilters;
    private final IFluidHandler handler = FluidAccess.handler(this::sources);
    public FluidAccessBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type,pos,state); }
    public List<FluidAccess.Source> sources() {
        return level==null || isRemoved() || !level.hasChunkAt(worldPosition) || level.getBlockEntity(worldPosition)!=this
            ? List.of() : FluidAccess.resolve(level,worldPosition,null);
    }
    public IFluidHandler handler(Direction side) {
        return handler;
    }
    @Override public void initialize() {
        loadedFilters = null;
        super.initialize();
        if (level != null && !level.isClientSide())
            ((FluidAccessBlock)getBlockState().getBlock()).refreshConnections(level, worldPosition);
    }
    @Override protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (filters != null) {
            clearFilters(registries);
            filters.updateFilterPresence();
        }
        super.read(tag, registries, clientPacket);
        loadedFilters = null;
        if (!clientPacket && filters != null) {
            loadedFilters = new CompoundTag();
            loadedFilters.put("Filters", tag.getList("Filters", Tag.TAG_COMPOUND).copy());
        }
    }
    private void clearFilters(HolderLookup.Provider registries) {
        // updateFilterPresence destroys removed slots and refunds real filter items.
        // Clear through native deserialization first: a rotation transfers ownership, it does not remove filters.
        for (Direction side : Direction.values()) {
            var filter = filters.get(side);
            if (filter != null) filter.read(new CompoundTag(), registries, false);
        }
    }
    @Override public void transform(BlockEntity blockEntity, StructureTransform transform) {
        if (filters == null || level == null) return;
        CompoundTag snapshot = loadedFilters;
        if (snapshot == null) {
            snapshot = new CompoundTag();
            filters.write(snapshot, level.registryAccess(), false);
        }
        restoreTransformedFilters(snapshot, transform);
    }
    public void restoreTransformedFilters(CompoundTag snapshot, StructureTransform transform) {
        if (filters == null || level == null) return;
        var registries = level.registryAccess();
        snapshot = snapshot.copy();
        loadedFilters = null;
        var entries = snapshot.getList("Filters", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.getCompound(i);
            Direction side = Direction.from3DDataValue(entry.getInt("Side"));
            entry.putInt("Side", transform.rotateFacing(transform.mirrorFacing(side)).get3DDataValue());
        }
        clearFilters(registries);
        filters.updateFilterPresence();
        filters.read(snapshot, registries, false);
        notifyUpdate();
        level.invalidateCapabilities(worldPosition);
    }
    public CompoundTag takeFilterSnapshotForRotation() {
        var snapshot = new CompoundTag();
        filters.write(snapshot, level.registryAccess(), false);
        clearFilters(level.registryAccess());
        loadedFilters = null;
        return snapshot;
    }
    public boolean accepts(Direction end, FluidStack fluid) {
        if (filters == null) return true;
        var own = filters.get(end);
        var other = filters.get(end.getOpposite());
        if (own != null && !own.test(fluid)) return false;
        return own == null || !own.getFilter().isEmpty() || other == null
            || other.getFilter().isEmpty() || !other.test(fluid);
    }
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        if (!((FluidAccessBlock)getBlockState().getBlock()).isBridge()) return;
        behaviours.add(filters=new SidedFilteringBehaviour(this,new ValueBoxTransform.Sided() {
            @Override protected Vec3 getSouthLocation() { return new Vec3(.5,.5,18.01/16d); }
            @Override public float getScale() { return .3f; }
            @Override protected boolean isSideActive(BlockState state,Direction side) { return side.getAxis()==state.getValue(FluidAccessBlock.FACING).getAxis(); }
        },(direction,filter)->filter.forFluids().withCallback(stack->{ loadedFilters=null; if(level!=null) level.invalidateCapabilities(worldPosition); }),
            direction->direction.getAxis()==getBlockState().getValue(FluidAccessBlock.FACING).getAxis()));
    }
    @Override public boolean addToGoggleTooltip(List<Component> tooltip,boolean sneaking) {
        if (getBlockState().getValue(FluidAccessBlock.POWERED)) {
            return false;
        }
        var fluids = new java.util.ArrayList<FluidStack>();
        var snapshot=sources();
        if (snapshot.isEmpty()) {
            dev.ccd.CCDTooltip.heading(tooltip, "ccd.gui.goggles.connection");
            dev.ccd.CCDTooltip.line(tooltip, net.minecraft.ChatFormatting.YELLOW, "ccd.fluid_hatch.no_container");
            return true;
        }
        for (var source:snapshot) for (int i=0, tanks=source.handler().getTanks();i<tanks;i++) {
            var fluid=source.handler().getFluidInTank(i);
            if(!source.filter().test(fluid)||fluid.isEmpty())continue;
            var existing=fluids.stream().filter(f->FluidStack.isSameFluidSameComponents(f,fluid)).findFirst();
            if(existing.isPresent())existing.get().setAmount((int)Math.min(Integer.MAX_VALUE,(long)existing.get().getAmount()+fluid.getAmount()));
            else fluids.add(fluid.copy());
        }
        dev.ccd.CCDTooltip.heading(tooltip,"create.gui.goggles.fluid_container");
        if(fluids.isEmpty())dev.ccd.CCDTooltip.line(tooltip,"ccd.goggles.no_fluids");
        for(var fluid:fluids) {
            com.simibubi.create.foundation.utility.CreateLang.fluidName(fluid).style(net.minecraft.ChatFormatting.GRAY).forGoggles(tooltip,1);
            com.simibubi.create.foundation.utility.CreateLang.builder().add(dev.ccd.CCDTooltip.amount(fluid.getAmount())).forGoggles(tooltip,1);
        }
        return true;
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
    }
}
