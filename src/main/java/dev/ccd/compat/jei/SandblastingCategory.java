package dev.ccd.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.compat.jei.category.ProcessingViaFanCategory;
import com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Separate fan presentation of the live polishing recipes; crafting recipes are not duplicated. */
public final class SandblastingCategory extends ProcessingViaFanCategory.MultiOutput<SandPaperPolishingRecipe> {
    public static final mezz.jei.api.recipe.RecipeType<RecipeHolder<SandPaperPolishingRecipe>> TYPE=
        mezz.jei.api.recipe.RecipeType.createRecipeHolderType(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ccd","sandblasting"));
    public SandblastingCategory(CreateRecipeCategory.Info<SandPaperPolishingRecipe> info){super(info);}
    @Override protected void renderAttachedBlock(GuiGraphics graphics){
        net.createmod.catnip.gui.element.GuiGameElement.of(dev.ccd.CCDFluids.QUICKSAND.get())
            .atLocal(0,0,2).scale(24).render(graphics);
    }
}
