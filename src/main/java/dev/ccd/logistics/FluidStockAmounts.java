package dev.ccd.logistics;

import com.simibubi.create.content.logistics.BigItemStack;
import dev.ccd.content.FluidSourceVaultBlockEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/** Translate known bottomless sources at the logistics boundary, never in physical storage. */
public final class FluidStockAmounts {
    private FluidStockAmounts() {}

    public static int available(Level level, FluidAccess.Source source, FluidStack fluid) {
        if (fluid.isEmpty()) return 0;
        if (level.getBlockEntity(source.identity()) instanceof dev.ccd.content.CopperWaterBasinBlockEntity basin
            && FluidStack.isSameFluidSameComponents(basin.getTankInventory().getFluid(), fluid))
            return BigItemStack.INF;
        if (level.getBlockEntity(source.identity()) instanceof FluidSourceVaultBlockEntity vault
            && vault.isInfinite() && FluidSourceVaultBlockEntity.eligible(fluid.getFluid())
            && FluidStack.isSameFluidSameComponents(vault.tank.getFluid(), fluid))
            return BigItemStack.INF;
        return Math.min(fluid.getAmount(), BigItemStack.INF);
    }
}
