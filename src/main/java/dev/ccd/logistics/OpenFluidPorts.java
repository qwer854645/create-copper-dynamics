package dev.ccd.logistics;

import dev.ccd.api.OpenFluidPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Open-container contract: explicit ports, native cauldrons, then datapack opt-ins. */
public final class OpenFluidPorts {
    private OpenFluidPorts() {}
    public static final TagKey<Block> OPEN_TOP=TagKey.create(Registries.BLOCK,ResourceLocation.fromNamespaceAndPath("ccd","open_fluid_containers"));
    public static Direction face(Level level,BlockPos pos){
        if(!level.hasChunkAt(pos))return null;
        if(level.getBlockEntity(pos) instanceof OpenFluidPort port)return port.openFluidFace();
        var state=level.getBlockState(pos);
        return state.getBlock() instanceof AbstractCauldronBlock || state.is(OPEN_TOP)?Direction.UP:null;
    }
    public static IFluidHandler handler(Level level,BlockPos pos,Direction side){
        var opening=face(level,pos);
        if(opening==null || side!=null&&side!=opening)return null;
        if(level.getBlockEntity(pos) instanceof OpenFluidPort port)return port.openFluidHandler();
        return level.getCapability(Capabilities.FluidHandler.BLOCK,pos,opening);
    }
}
