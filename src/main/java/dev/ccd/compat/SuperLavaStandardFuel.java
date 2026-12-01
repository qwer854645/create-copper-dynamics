package dev.ccd.compat;

/** Standard NeoForge fuel lookup, retaining the exact BucketItem fluid capability. */
@net.neoforged.fml.common.EventBusSubscriber(modid="ccd")
public final class SuperLavaStandardFuel {
    private SuperLavaStandardFuel(){}
    @net.neoforged.bus.api.SubscribeEvent
    public static void burnTime(net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent event){
        if(event.getItemStack().is(ProcessingMedia.ALL.getFirst().bucket.get()))
            event.setBurnTime(dev.ccd.CCDFeatures.enabled("seething_reagent")
                ?new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET).getBurnTime(event.getRecipeType()):0);
    }
}
