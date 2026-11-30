package dev.ccd.mixin;

import dev.ccd.content.FluidStockItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Stock tokens count mB, not items. Keep each screen's existing abbreviated amount. */
@Mixin(GuiGraphics.class)
abstract class FluidStockAmountUnitMixin {
    @ModifyVariable(method="renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
        at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int ccd$centerFluidLabel(int x,Font font,ItemStack stack,int originalX,int y,String label){
        if(!(stack.getItem() instanceof FluidStockItem)||label==null||label.isBlank())return x;
        String text=label.strip();
        if(!text.endsWith("mB"))text+="mB";
        // Vanilla decorations end at x+19; center the complete label on the
        // 16-pixel item instead of shifting by the suffix width alone.
        return x+font.width(text)/2-11;
    }
    @ModifyVariable(method="renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
        at=@At("HEAD"),argsOnly=true)
    private String ccd$fluidUnit(String label,Font font,ItemStack stack,int x,int y,String original){
        if(!(stack.getItem() instanceof FluidStockItem)||label==null||label.isBlank()||label.endsWith("mB"))return label;
        return label.strip()+"mB";
    }
}
