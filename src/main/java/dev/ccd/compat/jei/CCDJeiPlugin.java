package dev.ccd.compat.jei;

import dev.ccd.compat.ProcessingMedia;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.neoforge.NeoForgeTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import java.util.ArrayList;

@JeiPlugin
public final class CCDJeiPlugin implements IModPlugin {
    private boolean ownSandblasting;
    @Override public void registerCategories(mezz.jei.api.registration.IRecipeCategoryRegistration registration){
        ownSandblasting=dev.ccd.CCDFeatures.enabled("fluid_atomizer") && dev.ccd.CCDFeatures.enabled("quicksand")
            && dev.ccd.compat.FanCompat.sanding()==null;
        if(!ownSandblasting)return;
        var gui=registration.getJeiHelpers().getGuiHelper();
        var info=new com.simibubi.create.compat.jei.category.CreateRecipeCategory.Info<>(SandblastingCategory.TYPE,
            net.minecraft.network.chat.Component.translatable("ccd.recipe.sandblasting"),gui.createBlankDrawable(178,72),
            gui.createDrawableItemStack(new ItemStack(dev.ccd.CopperDynamics.FLUID_ATOMIZER.get())),
            java.util.List::<net.minecraft.world.item.crafting.RecipeHolder<com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe>>of,
            java.util.List.<java.util.function.Supplier<? extends ItemStack>>of());
        registration.addRecipeCategories(new SandblastingCategory(info));
    }
    @Override public void registerRecipes(mezz.jei.api.registration.IRecipeRegistration registration){
        if(!ownSandblasting)return;
        var level=net.minecraft.client.Minecraft.getInstance().level;
        if(level!=null)registration.addRecipes(SandblastingCategory.TYPE,
            level.getRecipeManager().getAllRecipesFor(com.simibubi.create.AllRecipeTypes.SANDPAPER_POLISHING.getType()));
    }
    private final java.util.Set<String> registeredCatalysts=new java.util.HashSet<>();
    @Override public void registerRecipeCatalysts(mezz.jei.api.registration.IRecipeCatalystRegistration registration) {
        registeredCatalysts.clear();
        for(String category:java.util.List.of("fan_washing","fan_smoking","fan_blasting","fan_haunting"))
            catalyst(registration,"fluid_atomizer","create",category);
        for (String category : java.util.List.of("mixing", "automatic_shapeless", "automatic_brewing", "packing", "automatic_packing"))
            catalyst(registration,"fluid_basin","create",category);
        catalyst(registration,"smart_faucet","create","spout_filling");
        catalyst(registration,"fluid_arm","create","spout_filling");
        if(ownSandblasting)catalyst(registration,"fluid_atomizer","ccd","sandblasting");
        catalyst(registration,"fluid_atomizer","create_aquatic_ambitions","channeling");
        for(String category:java.util.List.of("fan_snow_flow","fan_sand_blow","fan_breathed_wind"))
            catalyst(registration,"fluid_atomizer","create_more_catalysts",category);

        // JEI category IDs are upstream contracts, not always the fan processing type IDs.
        for(var rule:dev.ccd.compat.FanCompat.RULES) {
            if(dev.ccd.compat.FanCompat.find(rule.mod(),rule.type())==null)continue;
            String category=switch(rule.mod()) {
                case "createnetherindustry" -> "soul_stripping";
                case "garnished", "create_dragons_plus" -> rule.type();
                case "create_shimmer" -> rule.type();
                default -> "fan_"+rule.type();
            };
            catalyst(registration,"fluid_atomizer",rule.mod().equals("dndesires")||rule.mod().equals("createnuclear")?"create":rule.mod(),category);
        }
        for(String mod:java.util.List.of("create_dragons_plus","dndesires"))
            if(dev.ccd.compat.FanCompat.find(mod,"sanding")!=null)
                catalyst(registration,"fluid_atomizer",mod.equals("dndesires")?"create":mod,mod.equals("dndesires")?"fan_sanding":"sanding");
        if(dev.ccd.compat.FanCompat.find("create_dragons_plus","coloring_red")!=null)
            catalyst(registration,"fluid_atomizer","create_dragons_plus","coloring");
        for(var color:net.minecraft.world.item.DyeColor.values())
            if(dev.ccd.compat.FanCompat.find("garnished",color.getName()+"_dye_blowing")!=null)
                catalyst(registration,"fluid_atomizer","garnished",color.getName()+"_dye_blowing");
        registerDiscoveredCatalysts(registration);
    }
    private void registerDiscoveredCatalysts(mezz.jei.api.registration.IRecipeCatalystRegistration registration){
        var level=net.minecraft.client.Minecraft.getInstance().level;
        if(level==null || !dev.ccd.CCDFeatures.enabled("fluid_atomizer"))return;
        var types=new java.util.LinkedHashSet<ResourceLocation>();
        for(var fluid:net.minecraft.core.registries.BuiltInRegistries.FLUID){
            if(fluid==net.minecraft.world.level.material.Fluids.EMPTY || !dev.ccd.CCDFeatures.enabled(fluid))continue;
            for(var option:dev.ccd.atomizing.AtomizingRules.candidates(level,new FluidStack(fluid,1000))){
                var type=option.type();
                // Custom item rules share CCD's adapter; only an explicit fallback names an upstream process.
                if(option.recipe()!=null && !option.recipe().processingType().isEmpty())
                    type=dev.ccd.atomizing.AtomizingRules.parseType(option.recipe().processingType());
                if(type!=null){
                    var id=com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(type);
                    if(id!=null)types.add(id);
                }
            }
        }
        for(var id:types){
            // Registered exact IDs and the documented fan_ category convention; no unrelated categories.
            catalyst(registration,"fluid_atomizer",id.getNamespace(),id.getPath());
            catalyst(registration,"fluid_atomizer",id.getNamespace(),"fan_"+id.getPath());
        }
    }
    private void catalyst(mezz.jei.api.registration.IRecipeCatalystRegistration registration,
        String machine,String namespace,String category) {
        if(!dev.ccd.CCDFeatures.enabled(machine))return;
        var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ccd",machine));
        registration.getJeiHelpers().getRecipeType(ResourceLocation.fromNamespaceAndPath(namespace,category))
            .ifPresent(type->{
                if(registeredCatalysts.add(machine+"/"+type.getUid()))registration.addRecipeCatalyst(new ItemStack(item),type);
            });
    }
    @Override public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(dev.ccd.client.FluidFilterScreen.class, new mezz.jei.api.gui.handlers.IGhostIngredientHandler<dev.ccd.client.FluidFilterScreen>() {
            @Override public <I> java.util.List<Target<I>> getTargetsTyped(dev.ccd.client.FluidFilterScreen screen,
                mezz.jei.api.ingredients.ITypedIngredient<I> ingredient, boolean start) {
                FluidStack fluid = ingredient.getIngredient(NeoForgeTypes.FLUID_STACK).map(FluidStack::copy)
                    .orElseGet(() -> ingredient.getIngredient(VanillaTypes.ITEM_STACK).map(stack->dev.ccd.content.FluidStockItem.sample(stack,net.minecraft.client.Minecraft.getInstance().level)).orElse(FluidStack.EMPTY));
                if (fluid.isEmpty()) return java.util.List.of();
                var targets = new java.util.ArrayList<Target<I>>();
                for (int i=0;i<screen.targetCount();i++) {
                    final int slot=i;
                    targets.add(new Target<I>() {
                        @Override public net.minecraft.client.renderer.Rect2i getArea() { return screen.target(slot); }
                        @Override public void accept(I ignored) { screen.acceptFluid(slot, fluid); }
                    });
                }
                return targets;
            }
            @Override public void onComplete() {}
        });
    }
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath("ccd","visibility"); }
    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        var rare=dev.ccd.content.MetalPackages.LEMON.get();
        if(dev.ccd.CCDFeatures.enabled(rare))runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK,java.util.List.of(new ItemStack(rare)));
        var items=new ArrayList<ItemStack>(); var fluids=new ArrayList<FluidStack>();
        for(var item:net.minecraft.core.registries.BuiltInRegistries.ITEM)
            if(!dev.ccd.CCDFeatures.enabled(item))items.add(new ItemStack(item));
        for(var fluid:net.minecraft.core.registries.BuiltInRegistries.FLUID)
            if(!dev.ccd.CCDFeatures.enabled(fluid))fluids.add(new FluidStack(fluid,1000));
        for(var medium:ProcessingMedia.ALL) if(!medium.visible()) {
            items.add(new ItemStack(medium.bucket.get()));
            fluids.add(new FluidStack(medium.source.get(),1000));
            fluids.add(new FluidStack(medium.flowing.get(),1000));
        }
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,items);
        runtime.getIngredientManager().removeIngredientsAtRuntime(NeoForgeTypes.FLUID_STACK,fluids);
    }
}
