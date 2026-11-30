package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;
import dev.ccd.content.FluidStockItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The native stock keeper renders its quantity with a digit atlas, not item decorations. */
@Mixin(StockKeeperRequestScreen.class)
abstract class StockKeeperFluidUnitMixin {
    @WrapOperation(method="renderItemEntry",at=@At(value="INVOKE",target="Lcom/simibubi/create/content/logistics/stockTicker/StockKeeperRequestScreen;drawItemCount(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
    private void ccd$amount(StockKeeperRequestScreen screen,GuiGraphics graphics,int stock,int amount,
        Operation<Void> original,@Local(argsOnly=true) BigItemStack entry){
        if(!(entry.stack.getItem() instanceof FluidStockItem)){original.call(screen,graphics,stock,amount);return;}
        String text=(amount>=BigItemStack.INF?"∞":Integer.toString(amount))+" mB";
        var font=Minecraft.getInstance().font;
        graphics.pose().pushPose();
        graphics.pose().translate(14,10,0);
        graphics.pose().scale(.5f,.5f,.5f);
        graphics.drawString(font,text,-font.width(text)/2,0,0xffffff,true);
        graphics.pose().popPose();
    }
}
