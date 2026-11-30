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
        // Keep Create's digit atlas, abbreviation and native number anchor intact.
        original.call(screen,graphics,stock,amount);
        String number;
        if(amount>=BigItemStack.INF)number="+";
        else if(amount>=1_000_000)number=(amount/1_000_000)+"m";
        else if(amount>=10_000)number=(amount/1000)+"k";
        else if(amount>=1000)number=((amount*10/1000)/10f)+"k";
        else number=(amount<100?" ":"")+amount;
        int end=14+(int)Math.floor(-number.length()*2.5);
        for(char digit:number.toCharArray())end+=switch(digit){case ' '->4;case '.'->2;case 'm'->6;case '+'->8;default->5;};
        var font=Minecraft.getInstance().font;
        graphics.pose().pushPose();
        graphics.pose().translate(end+1,11,0);
        graphics.pose().scale(.5f,.5f,.5f);
        graphics.drawString(font,"mB",0,0,0xffffff,true);
        graphics.pose().popPose();
    }
}
