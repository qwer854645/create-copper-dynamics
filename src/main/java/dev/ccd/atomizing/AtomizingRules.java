package dev.ccd.atomizing;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import com.simibubi.create.AllFluids;
import com.simibubi.create.AllTags.AllFluidTags;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import dev.ccd.CCDConfig;
import dev.ccd.CopperDynamics;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

public final class AtomizingRules {
    private AtomizingRules() {}
    private static final AtomicLong REVISION = new AtomicLong();
    private record Cached(long revision, List<RecipeHolder<AtomizingRecipe>> recipes) {}
    private static final Map<RecipeManager, Cached> CACHES = new WeakHashMap<>();
    public record Selection(String id, AtomizingRecipe recipe, FanProcessingType type, int amount, int interval, boolean potion) {
        public String key() {
            return recipe!=null ? id : type==null ? id : typeKey(type);
        }
        public boolean hasAction() { return type != null || potion || id.equals("ccd:fertilizer") || recipe != null
            && (!recipe.effects().isEmpty() || recipe.damage() > 0 || !recipe.entityScript().isEmpty()); }
    }
    public static long revision() { return REVISION.get(); }
    public static List<Selection> candidates(Level level,FluidStack fluid) {
        if(fluid.isEmpty() || !dev.ccd.CCDFeatures.enabled(fluid.getFluid()))return List.of();
        var result=new java.util.LinkedHashMap<String,Selection>();
        for(var holder:recipes(level))if(holder.value().fluid().test(fluid)){
            var recipe=holder.value();
            // A highest-priority disabled definition remains an explicit medium veto.
            if(!recipe.enabled()){if(result.isEmpty())return List.of();continue;}
            var type=recipe.items().isEmpty()?parseType(recipe.processingType()):CopperDynamics.ATOMIZING_FAN_TYPE.get();
            if(recipe.items().isEmpty() && type==CopperDynamics.ATOMIZING_FAN_TYPE.get())type=null;
            var option=new Selection(holder.id().toString(),recipe,type,recipe.consumption().amount(),recipe.consumption().interval(),false);
            if(option.hasAction())result.put(option.key(),option);
        }
        var first=fallback(level,fluid);
        if(first!=null)result.putIfAbsent(first.key(),first);
        if(AllFluids.POTION.is(fluid.getFluid())){
            var potion=new Selection("ccd:potions",null,null,CCDConfig.ATOMIZER_POTION_COST.get(),20,true);
            result.putIfAbsent(potion.key(),potion);
        }
        var types=new java.util.LinkedHashSet<FanProcessingType>();
        if(first!=null)types.add(first.type());
        types.addAll(dev.ccd.api.FluidProcessingMappings.candidates(fluid));
        types.addAll(dev.ccd.compat.FanCompat.candidates(fluid));
        if(AllFluidTags.FAN_PROCESSING_CATALYSTS_BLASTING.matches(fluid.getFluid()))types.add(AllFanProcessingTypes.BLASTING);
        if(AllFluidTags.FAN_PROCESSING_CATALYSTS_SMOKING.matches(fluid.getFluid()))types.add(AllFanProcessingTypes.SMOKING);
        if(AllFluidTags.FAN_PROCESSING_CATALYSTS_HAUNTING.matches(fluid.getFluid()))types.add(AllFanProcessingTypes.HAUNTING);
        if(AllFluidTags.FAN_PROCESSING_CATALYSTS_SPLASHING.matches(fluid.getFluid()))types.add(AllFanProcessingTypes.SPLASHING);
        for(var type:types){
            if(type==null)continue;
            var id="ccd:alternative/"+typeKey(type);
            var option=new Selection(id,null,type,CCDConfig.ATOMIZER_NORMAL_COST.get(),20,false);
            result.putIfAbsent(option.key(),option);
        }
        return List.copyOf(result.values());
    }
    private static String typeKey(FanProcessingType type){
        return String.valueOf(com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(type));
    }
    public static void invalidate() { REVISION.incrementAndGet(); }
    public static synchronized Selection select(Level level, FluidStack fluid) {
        if (fluid.isEmpty() || !dev.ccd.CCDFeatures.enabled(fluid.getFluid())) return null;
        return candidates(level,fluid).stream().findFirst().orElse(null);
    }
    private static synchronized List<RecipeHolder<AtomizingRecipe>> recipes(Level level){
        var manager = level.getRecipeManager();
        Cached cached = CACHES.get(manager);
        if (cached == null || cached.revision != revision()) {
            var recipes = manager.getAllRecipesFor(CopperDynamics.ATOMIZING_TYPE.get()).stream()
                .sorted(Comparator.<RecipeHolder<AtomizingRecipe>>comparingInt(h -> h.value().priority()).reversed()
                    .thenComparing(h -> h.id().toString())).toList();
            CACHES.put(manager, cached = new Cached(revision(), recipes));
        }
        return cached.recipes;
    }
    private static Selection fallback(Level level,FluidStack fluid){
        if(fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get()))
            return new Selection("ccd:fertilizer",null,null,CCDConfig.ATOMIZER_POTION_COST.get(),20,false);
        var mapped=dev.ccd.api.FluidProcessingMappings.select(fluid);
        if(mapped!=null)return new Selection("ccd:mapped/"+com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(mapped),null,mapped,CCDConfig.ATOMIZER_NORMAL_COST.get(),20,false);
        if (AllFluids.POTION.is(fluid.getFluid()))
            return new Selection("ccd:potions", null, null, CCDConfig.ATOMIZER_POTION_COST.get(), 20, true);
        if(fluid.getFluid().getFluidType()==dev.ccd.CCDFluids.HAUNTING_TYPE.get())
            return new Selection("ccd:haunting",null,AllFanProcessingTypes.HAUNTING,CCDConfig.ATOMIZER_NORMAL_COST.get(),20,false);
        if(fluid.getFluid().getFluidType()==dev.ccd.CCDFluids.SLIME_TYPE.get())
            return new Selection("ccd:slime",null,dev.ccd.CopperDynamics.BULK_GLUING.get(),CCDConfig.ATOMIZER_NORMAL_COST.get(),20,false);
        if(fluid.getFluid().getFluidType()==dev.ccd.CCDFluids.QUICKSAND_TYPE.get())
            return new Selection("ccd:quicksand",null,SandblastingType.processingType(),CCDConfig.ATOMIZER_NORMAL_COST.get(),20,false);
        // Native fluid catalyst tags and priority, without fabricating blocks or a fake level.
        var compatible=dev.ccd.compat.FanCompat.select(fluid);
        if(compatible!=null) return new Selection("ccd:compat/"+com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(compatible),
            null,compatible,CCDConfig.ATOMIZER_NORMAL_COST.get(),20,false);
        FanProcessingType type = null;
        var f = fluid.getFluid();
        if (AllFluidTags.FAN_PROCESSING_CATALYSTS_BLASTING.matches(f)) type = AllFanProcessingTypes.BLASTING;
        if (AllFluidTags.FAN_PROCESSING_CATALYSTS_SMOKING.matches(f) && (type == null || type.getPriority() < AllFanProcessingTypes.SMOKING.getPriority())) type = AllFanProcessingTypes.SMOKING;
        if (AllFluidTags.FAN_PROCESSING_CATALYSTS_HAUNTING.matches(f) && (type == null || type.getPriority() < AllFanProcessingTypes.HAUNTING.getPriority())) type = AllFanProcessingTypes.HAUNTING;
        if (AllFluidTags.FAN_PROCESSING_CATALYSTS_SPLASHING.matches(f) && (type == null || type.getPriority() < AllFanProcessingTypes.SPLASHING.getPriority())) type = AllFanProcessingTypes.SPLASHING;
        if(type==null)type=dev.ccd.api.FluidProcessingMappings.discover(fluid);
        if(type==null&&dev.ccd.compat.ProcessingMedia.ALL.stream().anyMatch(m->m.type.get()==fluid.getFluidType()))
            type=CopperDynamics.ATOMIZING_FAN_TYPE.get();
        return type == null ? null : new Selection("ccd:native", null, type, CCDConfig.ATOMIZER_NORMAL_COST.get(), 20, false);
    }
    public static FanProcessingType parseType(String id) {
        var key=net.minecraft.resources.ResourceLocation.tryParse(id);
        return key==null?null:com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE.get(key);
    }
}
