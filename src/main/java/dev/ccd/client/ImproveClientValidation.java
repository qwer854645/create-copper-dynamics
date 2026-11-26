package dev.ccd.client;

/** Opt-in release class-loading smoke check, never active during ordinary play. */
@net.neoforged.fml.common.EventBusSubscriber(modid="ccd",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ImproveClientValidation {
    private static boolean ran;
    @net.neoforged.bus.api.SubscribeEvent
    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var client=net.minecraft.client.Minecraft.getInstance();
        if(ran||!Boolean.getBoolean("ccd.validateImprove")||!(client.screen instanceof net.minecraft.client.gui.screens.TitleScreen))return;
        ran=true;
        try {
            for(var name:java.util.List.of("TemplatePanelScreen","TemplateMaterialsScreen","ProcessManagerScreen"))
                Class.forName("com.molox.createimp.screen."+name);
            var helper=Class.forName("com.molox.createimp.compat.fluidlogistics.TemplateFluidDisplayHelper");
            var token=dev.ccd.content.FluidStockItem.of(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1));
            if(!(Boolean)helper.getMethod("isVirtualFluidDisplay",net.minecraft.world.item.ItemStack.class).invoke(null,token))throw new IllegalStateException("CCD fluid display unavailable");
            helper.getMethod("formatStorageAmount",int.class).invoke(null,2500);
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS client template screens transformed and CCD fluid display resolved");
        }catch(Throwable error){org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").error("FAIL client compatibility",error);}
        client.stop();
    }
}
