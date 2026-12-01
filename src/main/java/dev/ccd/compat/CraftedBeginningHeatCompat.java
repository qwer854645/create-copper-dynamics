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
            org.slf4j.LoggerFactory.getLogger("CCD-CraftedBeginning").info("Registered {} standard Create heat-level thermoregulator sources",count);
        }catch(ReflectiveOperationException|LinkageError|RuntimeException error){
            org.slf4j.LoggerFactory.getLogger("CCD-CraftedBeginning").error("Cannot register inherited Blaze Burner thermoregulator heat sources: unsupported API",error);
        }
    }

    public static <T> int registerBurners(SimpleRegistry<Block,T> registry,T nativeHandler,Iterable<Block> blocks){
        int count=0;
        for(var block:blocks){
            if(!block.defaultBlockState().hasProperty(BlazeBurnerBlock.HEAT_LEVEL))continue;
            var existing=registry.get(block);
            // A resolved value can come from an explicit entry OR a provider.
            // Class names cannot establish ownership: even the generic passive
            // handler may have been deliberately registered by another addon.
            // Preserve every existing decision, including passive/no-heat ones.
            if(existing!=null)continue;
            try{registry.register(block,nativeHandler);count++;}
            catch(IllegalArgumentException explicitRegistration){
                // Another registration may have arrived since the lookup. Only
                // suppress the collision if a handler is now actually present.
                if(registry.get(block)==null)throw explicitRegistration;
                org.slf4j.LoggerFactory.getLogger("CCD-CraftedBeginning").debug("Keeping existing heat handler for {}",block);
            }
        }
        return count;
    }
}
