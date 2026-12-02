package dev.ccd.content;

import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class BoosterPumpBlockEntity extends PumpBlockEntity {
    @Override protected void distributePressureTo(net.minecraft.core.Direction side) {
        if(dev.ccd.CCDFeatures.enabled(getBlockState()))super.distributePressureTo(side);
    }
    public BoosterPumpBlockEntity(BlockPos pos, BlockState state) {
        this(CopperDynamics.BOOSTER_PUMP_BE.get(), pos, state);
    }
    protected BoosterPumpBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public void initialize() {
        super.initialize();
        // Native speed-change detection can skip unchanged saved RPM; rebuild extended pressure after loading.
        if (level != null && (!level.isClientSide() || isVirtual())) updatePressureChange();
    }

    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
    }
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        if(!sneaking)return !tooltip.isEmpty();
        dev.ccd.CCDTooltip.heading(tooltip, "ccd.goggles.pumping");
        dev.ccd.CCDTooltip.stat(tooltip, "ccd.goggles.range", dev.ccd.CCDTooltip.number(
            dev.ccd.CCDConfig.boosterRange(com.simibubi.create.content.fluids.FluidPropagator.getPumpRange()))
            .append(net.minecraft.network.chat.Component.translatable("ccd.unit.blocks")));
        dev.ccd.CCDTooltip.stat(tooltip, "ccd.goggles.pressure_multiplier", dev.ccd.CCDTooltip.number(
            dev.ccd.CCDConfig.PUMP_PRESSURE_MULTIPLIER.get()).append("×"));
        return true;
    }
}
