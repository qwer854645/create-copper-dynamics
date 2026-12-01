package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Required catalysts participate in native matching but remain in their input slot. */
@Mixin(BasinRecipe.class)
abstract class FluidRecipeCatalystMixin {
    @WrapOperation(method="apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/items/IItemHandler;extractItem(IIZ)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack ccd$keepCatalyst(IItemHandler inventory,int slot,int amount,boolean simulate,Operation<ItemStack> original,@Local(argsOnly=true) Recipe<?> recipe,@Local(argsOnly=true) com.simibubi.create.content.processing.basin.BasinBlockEntity entity){
        if(!simulate&&recipe instanceof BasinRecipe basin&&!basin.getFluidResults().isEmpty()){
            var fluid=net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(basin.getFluidResults().getFirst().getFluid());
            String catalyst="ccd".equals(fluid.getNamespace())?switch(fluid.getPath()){
                case "purifying_solution"->"minecraft:nether_star";
                case "conduit_energy_fluid"->"minecraft:heart_of_the_sea";
                case "enriching_reagent"->"createnuclear:enriched_soul_soil";
                case "soul_stripping_reagent"->"createnetherindustry:mysterious_ancient_mechanism";
                default->"";
            }:"";
            var registered=entity.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ccd","mixing/"+fluid.getPath()));
            if(!catalyst.isEmpty()&&registered.isPresent()&&registered.get().value()==recipe
                &&net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(inventory.getStackInSlot(slot).getItem()).toString().equals(catalyst))simulate=true;
        }
        return original.call(inventory,slot,amount,simulate);
    }
}
