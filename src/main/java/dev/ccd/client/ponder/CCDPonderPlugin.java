package dev.ccd.client.ponder;

import dev.ccd.CopperDynamics;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import static com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.*;

public final class CCDPonderPlugin implements PonderPlugin {
    @Override public String getModId() { return CopperDynamics.ID; }
    @Override public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(id("fluid_arm_targets")).title("Targets for Mechanical Pipetting Arms")
            .description("Fluid transfer and item filling targets; closed tanks require a Fluid Hatch unless direct container access is enabled")
            .item(CopperDynamics.FLUID_ARM.get()).register();
        group(helper,id("fluid_arm_targets"),"fluid_arm","fluid_hatch","smart_fluid_hatch","fluid_basin","buffer_pump","faucet","smart_faucet","copper_collection_grate","smart_collection_grate","copper_water_basin","copper_water_supply","wire_mesh_lava_cage","tank_blaze_burner");
        for(String item:new String[]{"basin","item_drain","depot","belt","blaze_burner"})
            helper.addTagToComponent(ResourceLocation.fromNamespaceAndPath("create",item),id("fluid_arm_targets"));
        for(String item:new String[]{"cauldron","water_cauldron","lava_cauldron","powder_snow_cauldron"})
            helper.addTagToComponent(ResourceLocation.withDefaultNamespace(item),id("fluid_arm_targets"));
        group(helper,FLUIDS,
            "booster_pump","turning_booster_pump","vertical_turning_booster_pump","bidirectional_fluid_pump","redstone_fluid_pump","portable_fluid_pump","buffer_pump","omni_pump","fluid_transmitter","flow_meter","redstone_fluid_valve","three_way_valve");
        group(helper,FLUIDS,
            "smart_fluid_tank","horizontal_smart_fluid_tank","fluid_source_vault","fluid_basin","creative_delivery_fluid_tank","fluid_hatch","smart_fluid_hatch","fluid_access_port","fluid_bridge","copper_bucket","brass_bucket");
        group(helper,HIGH_LOGISTICS,
            "fluid_packager","fluid_repackager","fluid_gauge","fluid_stock","fluid_package","composite_package");
        group(helper,FLUIDS,
            "fluid_atomizer","fluid_arm","faucet","smart_faucet","tank_blaze_burner","haunting_bucket","slime_bucket","quicksand_bucket","seething_reagent_bucket","enriching_reagent_bucket","soul_stripping_reagent_bucket","explosive_slurry_bucket","resonant_solution_bucket","sculk_suspension_bucket","purifying_solution_bucket","withering_fluid_bucket","conduit_energy_fluid_bucket","moss_suspension_bucket","tear_solution_bucket","corrupting_fluid_bucket","smoking_fluid_bucket");
        group(helper,FLUIDS,
            "copper_collection_grate","smart_collection_grate","copper_water_basin","copper_water_supply","wire_mesh_lava_cage");
        group(helper,FLUIDS,"fluid_filter","fluid_attribute_filter");
        group(helper,KINETIC_APPLIANCES,"booster_pump","turning_booster_pump","vertical_turning_booster_pump","bidirectional_fluid_pump","redstone_fluid_pump","portable_fluid_pump","buffer_pump","omni_pump","fluid_arm","fluid_atomizer");
        group(helper,REDSTONE,"redstone_fluid_valve","three_way_valve","redstone_fluid_pump");
        group(helper,CREATIVE,"creative_delivery_fluid_tank");
        group(helper,THRESHOLD_SWITCH_TARGETS,"smart_fluid_tank","horizontal_smart_fluid_tank","fluid_source_vault","fluid_basin","buffer_pump","fluid_atomizer","tank_blaze_burner","creative_delivery_fluid_tank","fluid_access_port","fluid_bridge","fluid_packager","fluid_repackager");
        group(helper,ARM_TARGETS,"tank_blaze_burner","fluid_basin");
        group(helper,FLUIDS,"fluid_packager","fluid_repackager","fluid_gauge","fluid_stock","fluid_package","composite_package");
        for(var variant:dev.ccd.content.MetalPackages.VARIANTS){member(helper,variant.id(),HIGH_LOGISTICS);member(helper,variant.id(),FLUIDS);}
        member(helper,"copper_package_lemon",HIGH_LOGISTICS);
        member(helper,"copper_package_lemon",FLUIDS);
        if(dev.ccd.CCDFeatures.enabled("powder_snow"))helper.addTagToComponent(ResourceLocation.withDefaultNamespace("powder_snow_bucket"),FLUIDS);
    }
    private static void group(PonderTagRegistrationHelper<ResourceLocation> helper,ResourceLocation tag,String... items) {
        for(String item:items)member(helper,item,tag);
    }
    private static void member(PonderTagRegistrationHelper<ResourceLocation> helper,String item,ResourceLocation category) {
        if(dev.ccd.CCDFeatures.enabled(item))helper.addTagToComponent(id(item),category);
    }
    private static ResourceLocation[] categories(String item) {
        return switch(item) {
            case "fluid_packager","fluid_repackager","fluid_gauge" -> new ResourceLocation[]{FLUIDS,HIGH_LOGISTICS};
            case "creative_delivery_fluid_tank" -> new ResourceLocation[]{FLUIDS,CREATIVE};
            case "redstone_fluid_pump" -> new ResourceLocation[]{FLUIDS,KINETIC_APPLIANCES,REDSTONE};
            case "redstone_fluid_valve","three_way_valve" -> new ResourceLocation[]{FLUIDS,REDSTONE};
            case "booster_pump","turning_booster_pump","vertical_turning_booster_pump","bidirectional_fluid_pump","portable_fluid_pump","buffer_pump","omni_pump","fluid_arm","fluid_atomizer" -> new ResourceLocation[]{FLUIDS,KINETIC_APPLIANCES};
            default -> new ResourceLocation[]{FLUIDS};
        };
    }
    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"tank_blaze_burner_1"),"tank_blaze_burner");
        scene(helper,"tanks",CCDPonderScenes::infiniteVault,"fluid_source_vault");
        scene(helper,"tanks",CCDPonderScenes::fluidBasin,"fluid_basin");
        scene(helper,"packaging",CCDPonderScenes::packaging,"fluid_packager");
        scene(helper,"hatches",CCDPonderScenes::hatches,"fluid_hatch","smart_fluid_hatch");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_access_port_1"),"fluid_access_port");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_bridge_1"),"fluid_bridge");
        scene(helper,"tanks",CCDPonderScenes::tanks,"smart_fluid_tank");
        scene(helper,"tanks",CCDPonderScenes::horizontalTanks,"horizontal_smart_fluid_tank");
        scene(helper,"faucets",CCDPonderScenes::faucets,"faucet","smart_faucet");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_atomizer_1"),"fluid_atomizer");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_atomizer_2"),"fluid_atomizer");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_atomizer_3"),"fluid_atomizer");
        scene(helper,"hatches",CCDPonderScenes::fluidArm,"fluid_arm");
        scene(helper,"hatches",CCDPonderScenes::armFilling,"fluid_arm");
        scene(helper,"packaging",CCDPonderScenes::repackaging,"fluid_repackager");
        scene(helper,"packaging",CCDPonderScenes::mergingPackages,"fluid_repackager");
        scene(helper,"valves",CCDPonderScenes::valves,"three_way_valve");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"copper_collection_grate_1"),"copper_collection_grate","smart_collection_grate");
        scene(helper,"collection",CCDPonderScenes::waterSupply,"copper_water_supply");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_transmitter_1"),"fluid_transmitter");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"booster_pump_1"),"booster_pump");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"turning_booster_pump_1"),"turning_booster_pump","vertical_turning_booster_pump");
        scene(helper,"pumping",CCDPonderScenes::redstonePump,"redstone_fluid_pump");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"bidirectional_fluid_pump_1"),"bidirectional_fluid_pump");
        scene(helper,"pumping",CCDPonderScenes::portablePump,"portable_fluid_pump");
        scene(helper,"tanks",CCDPonderScenes::buffering,"buffer_pump");
        scene(helper,"tanks",CCDPonderScenes::bufferBasinOutput,"buffer_pump");
        scene(helper,"tanks",CCDPonderScenes::creativeSupply,"creative_delivery_fluid_tank");
        scene(helper,"pumping",CCDPonderScenes::omniPumping,"omni_pump");
        scene(helper,"imported/aaa",(b,u)->ImportedPonderScenes.play(b,u,"flow_meter_1"),"flow_meter");
        scene(helper,"valves",CCDPonderScenes::redstoneValve,"redstone_fluid_valve");
        scene(helper,"packaging",CCDPonderScenes::ordering,"fluid_gauge");
    }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("ccd",path); }
    private static void scene(PonderSceneRegistrationHelper<ResourceLocation> helper,String template,
        net.createmod.ponder.api.scene.PonderStoryBoard storyboard,String... items) {
        for(String item:items) if(dev.ccd.CCDFeatures.enabled(item)){
            var tags=new java.util.ArrayList<>(java.util.List.of(categories(item)));
            if(item.equals("fluid_arm"))tags.add(id("fluid_arm_targets"));
            helper.addStoryBoard(id(item),template,storyboard,tags.toArray(ResourceLocation[]::new));
        }
    }
}
