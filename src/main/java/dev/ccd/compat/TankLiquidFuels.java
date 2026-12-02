package dev.ccd.compat;

import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.fluids.FluidStack;
import java.util.*;

/** CCD-owned, reloadable fluid fuel definitions; independent of optional addons. */
@net.neoforged.fml.common.EventBusSubscriber(modid="ccd")
public final class TankLiquidFuels {
    private TankLiquidFuels(){}
    public record Rule(ResourceLocation id,ResourceLocation fluid,TagKey<net.minecraft.world.level.material.Fluid> tag,int amount,int ticks,boolean hot,int priority) {
        boolean matches(FluidStack stack){return fluid!=null?net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(stack.getFluid()).equals(fluid):stack.getFluid().is(tag);}
    }
    private static volatile List<Rule> rules=List.of();
    public static Rule parse(ResourceLocation id,JsonObject json){
        var input=json.getAsJsonObject("input");
        boolean exact=input.has("fluid");
        if(exact==input.has("tag"))throw new IllegalArgumentException("Specify exactly one fluid or tag");
        int amount=integer(input,"amount"),ticks=integer(json,"burn_time");
        if(amount<1||amount>4000||ticks<1||ticks>10000)throw new IllegalArgumentException("Fuel amount/ticks outside reservoir or heat capacity");
        return new Rule(id,exact?ResourceLocation.parse(input.get("fluid").getAsString()):null,
            exact?null:TagKey.create(Registries.FLUID,ResourceLocation.parse(input.get("tag").getAsString())),amount,ticks,
            booleanValue(json,"superheated",false),json.has("priority")?integer(json,"priority"):0);
    }
    private static boolean booleanValue(JsonObject json,String key,boolean fallback){
        if(!json.has(key))return fallback;
        var value=json.get(key);
        if(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isBoolean())throw new IllegalArgumentException(key+" must be a boolean");
        return value.getAsBoolean();
    }
    private static int integer(JsonObject json,String key){
        var value=json.get(key);
        if(value==null||!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException(key+" must be an integer");
        try{return value.getAsBigDecimal().intValueExact();}
        catch(ArithmeticException error){throw new IllegalArgumentException(key+" must be an integer in the 32-bit range",error);}
    }
    @net.neoforged.bus.api.SubscribeEvent public static void reload(net.neoforged.neoforge.event.AddReloadListenerEvent event){
        event.addListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)resources->{
            var loaded=new ArrayList<Rule>();
            for(var entry:resources.listResources("tank_liquid_fuels",id->id.getPath().endsWith(".json")).entrySet()){
                try(var reader=entry.getValue().openAsReader()){
                    var json=JsonParser.parseReader(reader).getAsJsonObject();
                    if(!booleanValue(json,"enabled",true))continue;
                    loaded.add(parse(entry.getKey(),json));
                }catch(Exception error){org.slf4j.LoggerFactory.getLogger("CCD-Tank-Fuels").error("Invalid liquid fuel {}",entry.getKey(),error);}
            }
            loaded.sort(Comparator.comparingInt(Rule::priority).reversed().thenComparing(r->r.id().toString()));
            rules=List.copyOf(loaded);
        });
    }
    public static LiquidFuelCompat.Fuel find(FluidStack fluid){
        if(fluid.isEmpty())return null;
        for(var rule:rules)if(rule.matches(fluid))return new LiquidFuelCompat.Fuel(rule.amount(),rule.ticks(),rule.hot());
        return null;
    }
}
