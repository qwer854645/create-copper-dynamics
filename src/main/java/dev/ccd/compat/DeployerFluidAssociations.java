package dev.ccd.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/** Optional public API lookup; older Deployer releases do not provide fluid associations. */
public final class DeployerFluidAssociations {
    private static final java.lang.reflect.Method GET = find();
    private DeployerFluidAssociations() {}
    private static java.lang.reflect.Method find() {
        if (!net.neoforged.fml.ModList.get().isLoaded("deployer")) return null;
        try {
            return Class.forName("net.liukrast.deployer.lib.logistics.fluid.FluidAssociations")
                .getMethod("get", Level.class, ItemStack.class);
        } catch (ClassNotFoundException | NoSuchMethodException absent) { return null; }
    }
    public static FluidStack sample(Level level, ItemStack stack) {
        if (GET == null || level == null || stack.isEmpty()) return FluidStack.EMPTY;
        try { return ((FluidStack) GET.invoke(null, level, stack)).copyWithAmount(1); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Deployer fluid association lookup failed", error); }
    }
}
