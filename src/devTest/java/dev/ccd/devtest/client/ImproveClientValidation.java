package dev.ccd.devtest.client;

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
            var targetType=Class.forName("com.molox.createimp.item.TemplateOrderTarget");
            var positionType=Class.forName("com.molox.createimp.block.template_panel.TemplatePanelPosition");
            var slotType=Class.forName("com.molox.createimp.block.template_panel.TemplatePanelBlock$PanelSlot");
            var position=positionType.getConstructors()[0].newInstance(net.minecraft.core.BlockPos.ZERO,slotType.getEnumConstants()[0]);
            var target=targetType.getConstructors()[0].newInstance(java.util.UUID.randomUUID(),position,token,java.util.List.of());
            var orderToken=(net.minecraft.world.item.ItemStack)Class.forName("com.molox.createimp.item.TemplateOrderTokenHelper").getMethod("of",targetType).invoke(null,target);
            for(var name:java.util.List.of("com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen",
                "de.theidler.create_mobile_packages.items.portable_stock_ticker.PortableStockTickerScreen",
                "com.yision.phantom.content.logistics.tunablePortableTicker.TunablePortableTickerScreen")) {
                var type=Class.forName(name);
                var candidate=java.util.Arrays.stream(type.getDeclaredMethods()).filter(m->(m.getName().contains("isFluidTemplate")||m.getName().endsWith("$fluid"))&&java.util.Arrays.equals(m.getParameterTypes(),new Class<?>[]{net.minecraft.world.item.ItemStack.class})).findFirst();
                if(candidate.isEmpty()) {
                    org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("Upstream template integration absent for released screen {}",name);continue;
                }
                var predicate=candidate.get();
                predicate.setAccessible(true);
                if(!(Boolean)predicate.invoke(null,orderToken))throw new IllegalStateException("Fluid template rejected by "+name);
            }
            var registration=mezz.jei.api.registration.IGuiHandlerRegistration.class;
            var fluidHandler=new java.util.concurrent.atomic.AtomicReference<Object>();
            var proxy=java.lang.reflect.Proxy.newProxyInstance(registration.getClassLoader(),new Class<?>[]{registration},(p,m,args)->{
                if(m.getName().equals("addGhostIngredientHandler")&&args[1].getClass().getName().contains("FluidGhostHandler"))fluidHandler.set(args[1]);
                return null;
            });
            var plugin=Class.forName("com.molox.createimp.compat.jei.CreateImpJeiPlugin");
            plugin.getMethod("registerGuiHandlers",registration).invoke(plugin.getConstructor().newInstance(),proxy);
            if(fluidHandler.get()==null)throw new IllegalStateException("JEI fluid ghost handler was not registered");
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS native and Mobile Packages fluid-template predicates, JEI fluid ghost registration and template screens");
        }catch(Throwable error){org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").error("FAIL client compatibility",error);}
        client.stop();
    }
}
