package dev.ccd.compat.factorycontroller;

import dev.ccd.CCDFeatures;
import dev.ccd.content.FluidGaugeBehaviour;
import dev.ccd.content.FluidStockItem;
import io.github.nbcss.createfactorycontroller.api.FluidKeyProvider;
import io.github.nbcss.createfactorycontroller.api.GaugeConfiguration;
import io.github.nbcss.createfactorycontroller.api.RegisterControllerResourcesEvent;
import io.github.nbcss.createfactorycontroller.api.SchematicImporter;
import io.github.nbcss.createfactorycontroller.api.SchematicPanel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidStack;

/** Optional Factory Controller 1.3 API bridge. Stock, promises and dispatch remain native Create logistics. */
public final class FactoryControllerCompat {
    public static final String GAUGE_ID = "CCD_FLUID_FACTORY_GAUGE";
    public static final FluidKeyProvider KEYS = new FluidKeyProvider() {
        @Override public boolean isKey(ItemStack stack) { return !FluidStockItem.fluid(stack).isEmpty(); }
        @Override public FluidStack fluidOf(ItemStack key) { return FluidStockItem.fluid(key).copy(); }
        @Override public ItemStack keyOf(FluidStack fluid) { return FluidStockItem.of(fluid); }
        @Override public ItemStack keyFromCarried(ItemStack carried) {
            return FluidStockItem.of(FluidStockItem.sample(carried));
        }
    };

    private FactoryControllerCompat() {}
    /** Controller installs a global fallback handler, including on blocks without item storage. */
    public static boolean isFallbackUnpacking(com.simibubi.create.api.packager.unpacking.UnpackingHandler handler,
        com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts context) {
        return handler == io.github.nbcss.createfactorycontroller.content.helper.ArrangementUnpackingHandler.INSTANCE
            && (context == null || !context.orderedCrafts().isEmpty()
                || !io.github.nbcss.createfactorycontroller.content.helper.ArrangementUnpackingHandler.isMarked(context.stacks()));
    }
    public static void register(IEventBus bus) { bus.addListener(FactoryControllerCompat::registerResources); }
    private static void registerResources(RegisterControllerResourcesEvent event) {
        if (!CCDFeatures.enabled("fluid_gauge") || !CCDFeatures.enabled("fluid_packager")) return;
        event.registerKeys(KEYS);
        event.registerGauge(GaugeConfiguration.builder(GAUGE_ID, ResourceLocation.parse("ccd:fluid_gauge"))
            .keys(KEYS).sortOrder("ff_ccd")
            .schematicImporter(new SchematicImporter() {
                @Override public boolean claims(SchematicPanel panel) {
                    return panel.panel() instanceof FluidGaugeBehaviour;
                }
                @Override public void read(SchematicPanel panel) {
                    if (panel.panel() instanceof FluidGaugeBehaviour fluid) {
                        panel.filter = fluid.getFilter().copy();
                        panel.target = fluid.count;
                        panel.recipeOutput = fluid.recipeOutput;
                    }
                }
            }).build());
    }
}
