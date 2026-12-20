package dev.ccd.mixin;

import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import dev.ccd.content.SmartItemDrainBlockEntity;
import dev.ccd.content.SmartDrainEmptying;
import net.createmod.catnip.data.Pair;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GenericItemEmptying.class)
abstract class SmartDrainEmptyingMixin {
    @Inject(method="canItemBeEmptied",at=@At("HEAD"),cancellable=true)
    private static void ccd$filter(Level level,ItemStack stack,CallbackInfoReturnable<Boolean> cir){
        var drain=SmartItemDrainBlockEntity.CONTEXT.get();
        if(drain!=null&&drain.filtered())cir.setReturnValue(!SmartDrainEmptying.empty(level,stack,true,drain).getFirst().isEmpty());
    }
    @Inject(method="emptyItem",at=@At("HEAD"),cancellable=true)
    private static void ccd$select(Level level,ItemStack stack,boolean simulate,CallbackInfoReturnable<Pair<FluidStack,ItemStack>> cir){
        var drain=SmartItemDrainBlockEntity.CONTEXT.get();
        if(drain!=null&&drain.filtered())cir.setReturnValue(SmartDrainEmptying.empty(level,stack,simulate,drain));
    }
}
