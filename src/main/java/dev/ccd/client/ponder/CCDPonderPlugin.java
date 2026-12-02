package dev.ccd.client.ponder;

import dev.ccd.CopperDynamics;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class CCDPonderPlugin implements PonderPlugin {
    @Override public String getModId() { return CopperDynamics.ID; }
    @Override public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        group(helper,"transport","Fluid Transport","Pumps, pipes and flow control","booster_pump",
            "booster_pump","turning_booster_pump","vertical_turning_booster_pump","bidirectional_fluid_pump","redstone_fluid_pump","portable_fluid_pump","buffer_pump","omni_pump","fluid_transmitter","flow_meter","redstone_fluid_valve","three_way_valve");
        group(helper,"storage","Fluid Storage","Storage and container access","smart_fluid_tank",
            "smart_fluid_tank","horizontal_smart_fluid_tank","fluid_source_vault","fluid_basin","creative_delivery_fluid_tank","fluid_hatch","smart_fluid_hatch","fluid_access_port","fluid_bridge","copper_bucket","brass_bucket");
        group(helper,"logistics","Fluid Logistics","Packaging, orders and stock replenishment","fluid_packager",
            "fluid_packager","fluid_repackager","fluid_gauge","fluid_stock","fluid_package","composite_package");
        group(helper,"processing","Fluid Processing","Filling, atomizing and heating","fluid_atomizer",
            "fluid_atomizer","fluid_arm","faucet","smart_faucet","tank_blaze_burner","haunting_bucket","slime_bucket","quicksand_bucket","seething_reagent_bucket","enriching_reagent_bucket","soul_stripping_reagent_bucket","explosive_slurry_bucket","resonant_solution_bucket","sculk_suspension_bucket","purifying_solution_bucket","withering_fluid_bucket","conduit_energy_fluid_bucket","moss_suspension_bucket","tear_solution_bucket","corrupting_fluid_bucket","smoking_fluid_bucket");
        group(helper,"collection","Fluid Collection","Collecting fluids and supplying water or lava","copper_collection_grate",
            "copper_collection_grate","smart_collection_grate","copper_water_basin","copper_water_supply","wire_mesh_lava_cage");
        for(String item:new String[]{"fluid_filter","fluid_attribute_filter"})
            for(String category:new String[]{"transport","storage","processing","collection"})member(helper,item,category);
        // Cross-functional devices use the same categories here and on their storyboards.
        for(String item:new String[]{"buffer_pump","creative_delivery_fluid_tank","fluid_transmitter","fluid_access_port","fluid_bridge","fluid_basin","fluid_arm","faucet","smart_faucet","copper_collection_grate","smart_collection_grate","copper_water_basin","copper_water_supply","wire_mesh_lava_cage"})
            for(String category:categories(item))member(helper,item,category);
        for(var variant:dev.ccd.content.MetalPackages.VARIANTS)member(helper,variant.id(),"logistics");
        member(helper,"copper_package_lemon","logistics");
        if(dev.ccd.CCDFeatures.enabled("powder_snow"))helper.addTagToComponent(ResourceLocation.withDefaultNamespace("powder_snow_bucket"),id("processing"));
    }
    private static void group(PonderTagRegistrationHelper<ResourceLocation> helper,String name,String title,String description,String icon,String... items) {
        helper.registerTag(id(name)).title(title).description(description)
            .item(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id(icon))).addToIndex().register();
        for(String item:items)member(helper,item,name);
    }
    private static void member(PonderTagRegistrationHelper<ResourceLocation> helper,String item,String category) {
        if(dev.ccd.CCDFeatures.enabled(item))helper.addTagToComponent(id(item),id(category));
    }
    private static String[] categories(String item) {
        return switch(item) {
            case "fluid_packager","fluid_repackager","fluid_gauge" -> new String[]{"logistics"};
            case "tank_blaze_burner","fluid_atomizer" -> new String[]{"processing"};
            case "fluid_arm" -> new String[]{"processing","transport"};
            case "faucet","smart_faucet" -> new String[]{"processing","transport"};
            case "copper_collection_grate","smart_collection_grate","copper_water_basin","copper_water_supply","wire_mesh_lava_cage" -> new String[]{"collection"};
            case "fluid_transmitter" -> new String[]{"transport"};
            case "buffer_pump","creative_delivery_fluid_tank","fluid_access_port","fluid_bridge" -> new String[]{"transport","storage"};
            case "fluid_basin" -> new String[]{"storage","processing"};
            case "fluid_source_vault","fluid_hatch","smart_fluid_hatch","smart_fluid_tank","horizontal_smart_fluid_tank" -> new String[]{"storage"};
            default -> new String[]{"transport"};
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
        for(String item:items) if(dev.ccd.CCDFeatures.enabled(item))helper.addStoryBoard(id(item),template,storyboard,
            java.util.Arrays.stream(categories(item)).map(CCDPonderPlugin::id).toArray(ResourceLocation[]::new));
    }
}
