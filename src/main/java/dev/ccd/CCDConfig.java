package dev.ccd;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server-side transport settings. Reopen the world after editing. */
public final class CCDConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DIFFUSER_WIDTH, DIFFUSER_HEIGHT, DIFFUSER_DEPTH;
    public static final ModConfigSpec.DoubleValue PUMP_STRESS_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PUMP_PRESSURE_MULTIPLIER;
    public static final ModConfigSpec.IntValue PUMP_RANGE_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue ARM_ALLOW_DIRECT_CONTAINER_INTERACTION;
    public static final ModConfigSpec.IntValue SMART_TANK_MAX_FLUIDS;
    public static final ModConfigSpec.BooleanValue VAULT_KEEP_CONTENTS_ON_BREAK;
    public static final ModConfigSpec.IntValue WATER_SUPPLY_RATE;
    public static final ModConfigSpec.IntValue TRANSMITTER_TRANSFER_AMOUNT;
    public static final ModConfigSpec.IntValue ATOMIZER_NORMAL_COST, ATOMIZER_POTION_COST;
    public static final ModConfigSpec.DoubleValue ATOMIZER_CONSUMPTION_MULTIPLIER;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> ATOMIZER_FLUID_MULTIPLIERS;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> ATOMIZER_FLUID_OVERRIDES;

    static {
        var builder = new ModConfigSpec.Builder();
        builder.translation("ccd.configuration.atomizerDiffuser").push("atomizerDiffuser");
        DIFFUSER_WIDTH=builder.comment("Maximum local width. Even values round up to the next odd number.").translation("ccd.configuration.atomizerDiffuser.width").defineInRange("width",15,1,63);
        DIFFUSER_HEIGHT=builder.comment("Maximum local height. Even values round up to the next odd number.").translation("ccd.configuration.atomizerDiffuser.height").defineInRange("height",15,1,63);
        DIFFUSER_DEPTH=builder.comment("Maximum forward depth. Even values round up to the next odd number.").translation("ccd.configuration.atomizerDiffuser.depth").defineInRange("depth",9,1,31);
        builder.pop();
        builder.translation("ccd.configuration.boosterPump").push("boosterPump");
        PUMP_STRESS_MULTIPLIER = builder.comment("Stress cost as a multiple of a Mechanical Pump at the same speed.")
            .translation("ccd.configuration.boosterPump.stressMultiplier")
            .worldRestart().defineInRange("stressMultiplier", 1.5, 1.0, 16.0);
        PUMP_PRESSURE_MULTIPLIER = builder.comment("Pumping pressure as a multiple of a Mechanical Pump at the same speed. Higher values increase flow rate.")
            .translation("ccd.configuration.boosterPump.pressureMultiplier")
            .worldRestart().defineInRange("pressureMultiplier", 2.0, 1.0, 16.0);
        PUMP_RANGE_MULTIPLIER = builder.comment("Pumping distance on either side as a multiple of the Mechanical Pump's configured range.")
            .translation("ccd.configuration.boosterPump.rangeMultiplier")
            .worldRestart().defineInRange("rangeMultiplier", 2, 1, 8);
        builder.pop();
        builder.translation("ccd.configuration.fluidArm").push("fluidArm");
        ARM_ALLOW_DIRECT_CONTAINER_INTERACTION = builder.comment(
            "Allow fluid arms to use fluid containers directly instead of requiring Fluid Hatches.",
            "Container faces and fluid filters still restrict transfer.")
            .translation("ccd.configuration.fluidArm.allowDirectContainerInteraction")
            .worldRestart().define("allowDirectContainerInteraction", false);
        builder.pop();
        builder.translation("ccd.configuration.smartTank").push("smartTank");
        SMART_TANK_MAX_FLUIDS = builder.comment("Maximum fluid types in one connected Smart Fluid Tank. Different fluid properties count separately.",
            "Lowering this limit keeps existing contents, but prevents additional types from being inserted.")
            .translation("ccd.configuration.smartTank.maxFluidTypes")
            .worldRestart().defineInRange("maxFluidTypes", 8, 1, 64);
        builder.pop();
        builder.translation("ccd.configuration.fluidSourceVault").push("fluidSourceVault");
        VAULT_KEEP_CONTENTS_ON_BREAK = builder.comment(
            "Preserve stored fluid and infinite-supply activation in the dropped Infinite Fluid Vault item.",
            "Applies to breaking and sneak-wrench collection. When false, the recovered item is empty.",
            "Does not change storage while placed or cargo carried by moving structures.")
            .translation("ccd.configuration.fluidSourceVault.keepContentsOnBreak")
            .define("keepContentsOnBreak", true);
        builder.pop();
        builder.translation("ccd.configuration.waterSupply").push("waterSupply");
        WATER_SUPPLY_RATE = builder.comment("[in mB/t per adjacent container] Automatic water supply rate.",
            "-1 fills the available capacity in one operation. 0 disables automatic supply.",
            "Manual filling remains available. Water is supplied periodically rather than every tick.")
            .translation("ccd.configuration.waterSupply.rate")
            .worldRestart().defineInRange("rate", 1000, -1, Integer.MAX_VALUE);
        builder.pop();
        builder.translation("ccd.configuration.fluidTransmitter").push("fluidTransmitter");
        TRANSMITTER_TRANSFER_AMOUNT = builder.comment("Maximum fluid transferred per operation, in mB, for an entire transmitter chain.",
            "The interval follows Create's defaultExtractionTimer; adding transmitters does not multiply throughput.")
            .translation("ccd.configuration.fluidTransmitter.transferAmount")
            .defineInRange("transferAmount", 1000, 1, Integer.MAX_VALUE);
        builder.pop();
        builder.translation("ccd.configuration.atomizer").push("atomizer");
        ATOMIZER_CONSUMPTION_MULTIPLIER = builder.comment(
            "Multiplier for all atomizer fluid consumption, including custom recipe costs.",
            "0 consumes no fluid but still requires a matching fluid in the tank. 1 uses the configured/recipe cost.",
            "Positive fractional costs round up to one mB per consumption interval. Per-fluid forced overrides take precedence.")
            .translation("ccd.configuration.atomizer.consumptionMultiplier")
            .worldRestart().defineInRange("consumptionMultiplier", 0.0, 0.0, 100.0);
        ATOMIZER_FLUID_MULTIPLIERS = builder.comment(
            "Per-fluid atomizer consumption multipliers: [\"minecraft:water=0.5\", \"create:potion=2.0\"].",
            "Final cost = configured/recipe cost * consumptionMultiplier * matching fluid multiplier, rounded up.",
            "Unlisted fluids use 1.0. Values range from 0 to 100. The last entry for an ID wins.",
            "Matches the exact registered fluid ID; potion variants share the potion fluid's multiplier.",
            "A zero global multiplier makes fluids free unless a forced override is present. A matching fluid is always required.")
            .translation("ccd.configuration.atomizer.fluidConsumptionMultipliers")
            .worldRestart().defineListAllowEmpty("fluidConsumptionMultipliers",java.util.List.of(),()->"minecraft:water=1.0",CCDConfig::validFluidMultiplier);
        ATOMIZER_FLUID_OVERRIDES = builder.comment(
            "Forced per-fluid final costs, in mB per consumption interval: [\"minecraft:water=5\", \"create:potion=20\"].",
            "Highest priority: replaces recipe/base costs and bypasses global and per-fluid multipliers, even when global is 0.",
            "Does not change the consumption interval: native processing uses 20 ticks; custom recipes keep their interval.",
            "Exact registered fluid ID. Unlisted fluids keep normal rules. Integer values 0..4000; last matching entry wins.",
            "0 is free but still requires matching fluid. Does not enable unavailable processing or disabled fluids.")
            .translation("ccd.configuration.atomizer.fluidConsumptionOverrides")
            .worldRestart().defineListAllowEmpty("fluidConsumptionOverrides",java.util.List.of("create:potion=2"),()->"minecraft:water=5",CCDConfig::validFluidOverride);
        ATOMIZER_NORMAL_COST = builder.comment("[in mB per second] Fluid consumed when atomizing a fan-processing medium. Custom recipes may override this.")
            .translation("ccd.configuration.atomizer.normalConsumption")
            .worldRestart().defineInRange("normalConsumption", 10, 1, 4000);
        ATOMIZER_POTION_COST = builder.comment("[in mB per second] Potion consumed while spraying potion effects. Custom recipes may override this.")
            .translation("ccd.configuration.atomizer.potionConsumption")
            .worldRestart().defineInRange("potionConsumption", 25, 1, 4000);
        builder.pop();
        SPEC = builder.build();
    }

    public static int boosterRange(int nativeRange) {
        return (int) Math.min(Integer.MAX_VALUE, (long) nativeRange * PUMP_RANGE_MULTIPLIER.get());
    }
    private static boolean validFluidMultiplier(Object value){
        if(!(value instanceof String entry))return false;
        int split=entry.indexOf('=');if(split<=0||net.minecraft.resources.ResourceLocation.tryParse(entry.substring(0,split).trim())==null)return false;
        try{double number=Double.parseDouble(entry.substring(split+1).trim());return Double.isFinite(number)&&number>=0&&number<=100;}
        catch(NumberFormatException error){return false;}
    }
    public static double atomizerFluidMultiplier(net.minecraft.world.level.material.Fluid fluid){
        String id=net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid).toString();double result=1;
        for(String entry:ATOMIZER_FLUID_MULTIPLIERS.get()){
            int split=entry.indexOf('=');
            if(split>0&&entry.substring(0,split).trim().equals(id)&&validFluidMultiplier(entry))result=Double.parseDouble(entry.substring(split+1).trim());
        }
        return result;
    }
    private static boolean validFluidOverride(Object value){
        if(!(value instanceof String entry))return false;
        int split=entry.indexOf('=');
        if(split<=0||net.minecraft.resources.ResourceLocation.tryParse(entry.substring(0,split).trim())==null)return false;
        try{int amount=Integer.parseInt(entry.substring(split+1).trim());return amount>=0&&amount<=4000;}
        catch(NumberFormatException error){return false;}
    }
    public static java.util.OptionalInt atomizerFluidOverride(net.minecraft.world.level.material.Fluid fluid){
        String id=net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid).toString();
        var result=java.util.OptionalInt.empty();
        for(String entry:ATOMIZER_FLUID_OVERRIDES.get()){
            int split=entry.indexOf('=');
            if(split>0&&entry.substring(0,split).trim().equals(id)&&validFluidOverride(entry))result=java.util.OptionalInt.of(Integer.parseInt(entry.substring(split+1).trim()));
        }
        return result;
    }

    private CCDConfig() {}

    public static int bufferPumpRange(int nativeRange) {
        return nativeRange + (boosterRange(nativeRange) - nativeRange) / 2;
    }


}
