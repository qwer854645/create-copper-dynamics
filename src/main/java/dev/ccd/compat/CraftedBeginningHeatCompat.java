package dev.ccd.compat;

import com.simibubi.create.api.registry.SimpleRegistry;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;

/** Optional thermoregulator API bridge; reuse the provider's own heat mapping. */
public final class CraftedBeginningHeatCompat {
    private static final String API="net.ty.createcraftedbeginning.api.thermoregulatorhandlers.";
    private static final String CONTENT="net.ty.createcraftedbeginning.content.airtights.handlers.thermoregulator.contents.";
    private CraftedBeginningHeatCompat(){}

    public static void setup(){
        if(!ModList.get().isLoaded("createcraftedbeginning"))return;
        try{
            var handlerType=Class.forName(API+"AirtightThermoregulatorHandler");
            Object registry=handlerType.getField("REGISTRY").get(null);
            if(!(registry instanceof SimpleRegistry<?,?> simple))throw new IllegalStateException("Unsupported thermoregulator registry");
            Object nativeHandler=Class.forName(CONTENT+"BlazeBurnerThermoregulatorHandler").getConstructor().newInstance();
            @SuppressWarnings("unchecked") var typed=(SimpleRegistry<Block,Object>)simple;
            int count=registerBurners(typed,nativeHandler,BuiltInRegistries.BLOCK);
            org.slf4j.LoggerFactory.getLogger("CCD-CraftedBeginning").info("Registered {} inherited Blaze Burner thermoregulator heat sources",count);
        }catch(ReflectiveOperationException|LinkageError|RuntimeException error){
            org.slf4j.LoggerFactory.getLogger("CCD-CraftedBeginning").error("Cannot register inherited Blaze Burner thermoregulator heat sources: unsupported API",error);
        }
    }

    public static <T> int registerBurners(SimpleRegistry<Block,T> registry,T nativeHandler,Iterable<Block> blocks){
        int count=0;
        for(var block:blocks){
            if(!(block instanceof BlazeBurnerBlock))continue;
            var existing=registry.get(block);
            // Retain specialized addon handlers. Replace only the provider's generic
            // no-heat/passive fallback, which cannot represent burner heat levels.
            if(existing!=null&&!existing.getClass().getName().equals(CONTENT+"PassiveBoilerHeatersThermoregulatorHandler")
                &&!existing.getClass().getName().equals(API+"DefaultThermoregulatorHandler"))continue;
            try{registry.register(block,nativeHandler);count++;}
            catch(IllegalArgumentException explicitRegistration){
                // SimpleRegistry rejects duplicate explicit entries. A deliberately
                // registered passive handler also belongs to its registering addon.
                org.slf4j.LoggerFactory.getLogger("CCD-CraftedBeginning").debug("Keeping explicit heat handler for {}",block);
            }
        }
        return count;
    }
}
