package dev.ccd.client.ponder;

import dev.ccd.CopperDynamics;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class CCDPonderPlugin implements PonderPlugin {
    @Override public String getModId() { return CopperDynamics.ID; }
    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"tank_blaze_burner_1"),"tank_blaze_burner");
        scene(helper,"tanks",CCDPonderScenes::infiniteVault,"fluid_source_vault");
        scene(helper,"tanks",CCDPonderScenes::fluidBasin,"fluid_basin");
        scene(helper,"packaging",CCDPonderScenes::packaging,"fluid_packager");
        scene(helper,"hatches",CCDPonderScenes::hatches,"fluid_hatch");
        scene(helper,"hatches",CCDPonderScenes::smartHatch,"smart_fluid_hatch");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_access_port_1"),"fluid_access_port");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_bridge_1"),"fluid_bridge");
        scene(helper,"tanks",CCDPonderScenes::tanks,"smart_fluid_tank");
        scene(helper,"tanks",CCDPonderScenes::horizontalTanks,"horizontal_smart_fluid_tank");
        scene(helper,"faucets",CCDPonderScenes::faucets,"faucet");
        scene(helper,"faucets",CCDPonderScenes::smartFaucet,"smart_faucet");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_atomizer_1"),"fluid_atomizer");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_atomizer_2"),"fluid_atomizer");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"fluid_atomizer_3"),"fluid_atomizer");
        scene(helper,"hatches",CCDPonderScenes::fluidArm,"fluid_arm");
        scene(helper,"hatches",CCDPonderScenes::armFilling,"fluid_arm");
        scene(helper,"packaging",CCDPonderScenes::repackaging,"fluid_repackager");
        scene(helper,"packaging",CCDPonderScenes::mergingPackages,"fluid_repackager");
        scene(helper,"valves",CCDPonderScenes::valves,"three_way_valve");
        scene(helper,"imported/basic",(b,u)->ImportedPonderScenes.play(b,u,"three_way_valve_1"),"three_way_valve");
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
        for(String item:items) if(dev.ccd.CCDFeatures.enabled(item))helper.addStoryBoard(id(item),template,storyboard);
    }
}
