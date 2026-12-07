package dev.ccd.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.ccd.compat.BrowserVisibility;

@EmiEntrypoint
public final class CCDEmiPlugin implements EmiPlugin {
    @Override public void register(EmiRegistry registry) {
        registry.addRecipeHandler(com.simibubi.create.AllMenuTypes.STOCK_KEEPER_REQUEST.get(),new FluidStockRecipeHandler());
        registry.addDragDropHandler(com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterScreen.class,(screen,ingredient,x,y)->{
            var menu=screen.getMenu();
            for(int i=0;i<menu.ghostInventory.getSlots();i++){
                var slot=menu.getSlot(36+i);
                if(x<screen.getGuiLeft()+slot.x||x>=screen.getGuiLeft()+slot.x+16||y<screen.getGuiTop()+slot.y||y>=screen.getGuiTop()+slot.y+16)continue;
                for(var stack:ingredient.getEmiStacks()){
                    var fluid=stack.getKey() instanceof net.minecraft.world.level.material.Fluid source
                        ?new net.neoforged.neoforge.fluids.FluidStack(source.builtInRegistryHolder(),1,stack.getComponentChanges())
                        :dev.ccd.content.FluidStockItem.sample(stack.getItemStack(),net.minecraft.client.Minecraft.getInstance().level);
                    if(fluid.isEmpty())continue;
                    var token=dev.ccd.content.FluidStockItem.of(fluid);
                    menu.ghostInventory.setStackInSlot(i,token);
                    net.createmod.catnip.platform.CatnipServices.NETWORK.sendToServer(new com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket(token,i));
                    return true;
                }
            }
            return false;
        });
        registry.addDragDropHandler(com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSetItemScreen.class,(screen,ingredient,x,y)->{
            if(!(screen.getMenu().contentHolder instanceof dev.ccd.content.FluidGaugeBehaviour))return false;
            var slot=screen.getMenu().getSlot(36);
            if(x<screen.getGuiLeft()+slot.x||x>=screen.getGuiLeft()+slot.x+16||y<screen.getGuiTop()+slot.y||y>=screen.getGuiTop()+slot.y+16)return false;
            for(var stack:ingredient.getEmiStacks()){
                var fluid=stack.getKey() instanceof net.minecraft.world.level.material.Fluid source
                    ?new net.neoforged.neoforge.fluids.FluidStack(source.builtInRegistryHolder(),1,stack.getComponentChanges())
                    :dev.ccd.content.FluidStockItem.sample(stack.getItemStack(),net.minecraft.client.Minecraft.getInstance().level);
                if(fluid.isEmpty())continue;
                var token=dev.ccd.content.FluidStockItem.of(fluid);
                screen.getMenu().ghostInventory.setStackInSlot(0,token);
                net.createmod.catnip.platform.CatnipServices.NETWORK.sendToServer(new com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket(token,0));
                return true;
            }
            return false;
        });
        registry.addDragDropHandler(dev.ccd.client.FluidFilterScreen.class, (screen, ingredient, x, y) -> {
            for (var stack : ingredient.getEmiStacks()) {
                net.neoforged.neoforge.fluids.FluidStack fluid;
                if (stack.getKey() instanceof net.minecraft.world.level.material.Fluid source)
                    fluid = new net.neoforged.neoforge.fluids.FluidStack(source.builtInRegistryHolder(), 1, stack.getComponentChanges());
                else fluid = dev.ccd.content.FluidStockItem.sample(stack.getItemStack(),net.minecraft.client.Minecraft.getInstance().level);
                if (fluid.isEmpty()) continue;
                for (int i=0;i<screen.targetCount();i++) if(screen.target(i).contains(x,y)) {
                    screen.acceptFluid(i,fluid); return true;
                }
            }
            return false;
        });
        registry.removeEmiStacks(stack->BrowserVisibility.hidden(stack.getKey()));
    }
}
