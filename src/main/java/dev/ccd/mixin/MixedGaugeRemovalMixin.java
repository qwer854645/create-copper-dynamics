package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.simibubi.create.content.logistics.factoryBoard.*;
import dev.ccd.logistics.MixedGaugeHost;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(FactoryPanelBlock.class)
abstract class MixedGaugeRemovalMixin {
    @WrapOperation(method={"lambda$tryDestroySubPanelFirst$3","lambda$onSneakWrenched$0"},
        at=@At(value="INVOKE",target="Lcom/tterrag/registrate/util/entry/BlockEntry;asStack()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack ccd$slotDrop(com.tterrag.registrate.util.entry.BlockEntry<?> entry,Operation<ItemStack> original,
        @Local(argsOnly=true) FactoryPanelBlockEntity host,@Local(argsOnly=true) FactoryPanelBlock.PanelSlot slot) {
        if(host.panels.get(slot) instanceof dev.ccd.content.FluidGaugeBehaviour)
            return MixedGaugeHost.item(host.panels.get(slot));
        return original.call(entry);
    }
}
