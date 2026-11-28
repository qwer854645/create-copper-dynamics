package dev.ccd.content;

import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

public final class WireMeshLavaCageBlockEntity extends CopperWaterBasinBlockEntity {
    public WireMeshLavaCageBlockEntity(BlockPos pos, BlockState state) {
        super(CopperDynamics.WIRE_MESH_LAVA_CAGE_BE.get(), pos, state);
    }
    @Override protected SmartFluidTank createInventory() { return new FixedSourceTank(Fluids.LAVA, this::onFluidStackChanged); }
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> tooltip, boolean sneaking) {
        dev.ccd.CCDTooltip.heading(tooltip, "ccd.gui.goggles.lava_source");
        dev.ccd.CCDTooltip.line(tooltip, net.minecraft.ChatFormatting.AQUA, "ccd.lava_cage.infinite");
        dev.ccd.CCDTooltip.stat(tooltip, "ccd.source_vault.fluid",
            dev.ccd.compat.FluidNames.name(getTankInventory().getFluid()).copy().withStyle(net.minecraft.ChatFormatting.AQUA));
        dev.ccd.CCDTooltip.line(tooltip, "ccd.lava_cage.disposal");
        return true;
    }
}
