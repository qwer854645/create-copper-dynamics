package dev.ccd.gametest;

import java.lang.reflect.Proxy;
import java.util.*;
import dev.ccd.client.ponder.CCDPonderPlugin;
import net.createmod.ponder.api.registration.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class PonderAssociationTests {
    @SuppressWarnings("unchecked")
    @GameTest(template="empty")
    public static void publicComponentsAndStoryboardsHaveRelatedEntries(GameTestHelper h) {
        var categories=new HashSet<>(Set.of(com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.FLUIDS,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.HIGH_LOGISTICS,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.KINETIC_APPLIANCES,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.REDSTONE,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.CREATIVE,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.THRESHOLD_SWITCH_TARGETS,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.ARM_TARGETS));
        var fluidArmTargets=ResourceLocation.fromNamespaceAndPath("ccd","fluid_arm_targets");
        categories.add(fluidArmTargets);
        var tagBuilder=(TagBuilder)Proxy.newProxyInstance(TagBuilder.class.getClassLoader(),new Class<?>[]{TagBuilder.class},
            (proxy,method,args)->method.getReturnType()==void.class?null:proxy);
        var members=new HashMap<ResourceLocation,Set<ResourceLocation>>();
        var tags=(PonderTagRegistrationHelper<ResourceLocation>)Proxy.newProxyInstance(PonderTagRegistrationHelper.class.getClassLoader(),new Class<?>[]{PonderTagRegistrationHelper.class},(proxy,method,args)->{
            if(method.getName().equals("registerTag")){
                h.assertTrue(args[0].equals(fluidArmTargets),"Unexpected custom category");
                return tagBuilder;
            }
            if(method.getName().equals("addTagToComponent")){
                h.assertTrue(categories.contains((ResourceLocation)args[1]),"Unexpected non-native category");
                members.computeIfAbsent((ResourceLocation)args[0],k->new HashSet<>()).add((ResourceLocation)args[1]);
            }
            return null;
        });
        var plugin=new CCDPonderPlugin();plugin.registerTags(tags);
        for(var member:members.keySet()){
            h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(member),"Association points to a block without an item: "+member);
            String path=member.getPath();
            h.assertTrue(!path.equals("fluid_stock")&&!path.equals("fluid_package")&&!path.equals("composite_package")&&!path.startsWith("copper_package_")&&!path.startsWith("brass_package_"),"Cargo or placeholder leaked into Ponder associations: "+member);
        }
        h.assertTrue(members.getOrDefault(ResourceLocation.fromNamespaceAndPath("create","belt_connector"),Set.of()).contains(fluidArmTargets),"Pipetting targets must use the belt item");
        h.assertTrue(members.get(ResourceLocation.fromNamespaceAndPath("ccd","tank_blaze_burner")).contains(com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.ARM_TARGETS),"Burner missing native arm target association");
        h.assertTrue(members.get(ResourceLocation.fromNamespaceAndPath("ccd","fluid_basin")).contains(com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.ARM_TARGETS),"Fluid basin missing native arm target association");
        for(String target:new String[]{"fluid_hatch","smart_fluid_hatch","fluid_basin","buffer_pump","faucet","smart_faucet","copper_collection_grate","smart_collection_grate","copper_water_basin","copper_water_supply","wire_mesh_lava_cage","tank_blaze_burner"}){
            if(dev.ccd.CCDFeatures.enabled(target))h.assertTrue(members.getOrDefault(ResourceLocation.fromNamespaceAndPath("ccd",target),Set.of()).contains(fluidArmTargets),"Missing pipetting target: "+target);
        }
        var expected=Map.ofEntries(
            Map.entry("fluid_arm",Set.of("fluids","kinetic_appliances")),
            Map.entry("fluid_transmitter",Set.of("fluids")),
            Map.entry("buffer_pump",Set.of("fluids","kinetic_appliances")),
            Map.entry("creative_delivery_fluid_tank",Set.of("fluids","creative")),
            Map.entry("fluid_access_port",Set.of("fluids")),
            Map.entry("fluid_bridge",Set.of("fluids")),
            Map.entry("fluid_basin",Set.of("fluids")),
            Map.entry("smart_faucet",Set.of("fluids")),
            Map.entry("redstone_fluid_valve",Set.of("fluids","redstone")),
            Map.entry("redstone_fluid_pump",Set.of("fluids","kinetic_appliances","redstone")),
            Map.entry("copper_collection_grate",Set.of("fluids")),
            Map.entry("smart_collection_grate",Set.of("fluids")),
            Map.entry("copper_water_basin",Set.of("fluids")),
            Map.entry("copper_water_supply",Set.of("fluids")),
            Map.entry("wire_mesh_lava_cage",Set.of("fluids")),
            Map.entry("fluid_packager",Set.of("fluids","high_logistics")),
            Map.entry("fluid_repackager",Set.of("fluids","high_logistics")),
            Map.entry("fluid_gauge",Set.of("fluids","high_logistics")));
        for(var entry:expected.entrySet()){
            if(!dev.ccd.CCDFeatures.enabled(entry.getKey()))continue;
            var id=ResourceLocation.fromNamespaceAndPath("ccd",entry.getKey());
            var actual=new HashSet<String>();
            for(var category:members.getOrDefault(id,Set.of()))
                if(!category.equals(com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.THRESHOLD_SWITCH_TARGETS)
                    &&!category.equals(com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.ARM_TARGETS)
                    &&!category.equals(fluidArmTargets))actual.add(category.getPath());
            h.assertTrue(actual.equals(entry.getValue()),"Incorrect functional categories: "+id+" / "+actual);
        }
        var scenes=(PonderSceneRegistrationHelper<ResourceLocation>)Proxy.newProxyInstance(PonderSceneRegistrationHelper.class.getClassLoader(),new Class<?>[]{PonderSceneRegistrationHelper.class},(proxy,method,args)->{
            if(method.getName().equals("addStoryBoard")){
                var item=(ResourceLocation)args[0];var related=(ResourceLocation[])args[3];
                h.assertTrue(related.length>0,"Storyboard has no category: "+item);
                for(var category:related)h.assertTrue(categories.contains(category)&&members.getOrDefault(item,Set.of()).contains(category),"Storyboard category missing from component: "+item+" / "+category);
            }
            return null;
        });
        plugin.registerScenes(scenes);
        for(var entry:net.minecraft.core.registries.BuiltInRegistries.ITEM.entrySet()){
            var id=entry.getKey().location();
            if(!id.getNamespace().equals("ccd")||!dev.ccd.CCDFeatures.enabled(id))continue;
            if(Set.of("fluid_arm_cargo","incomplete_fluid_source_vault","fluid_stock","fluid_package","composite_package").contains(id.getPath())
                ||id.getPath().startsWith("copper_package_")||id.getPath().startsWith("brass_package_"))continue;
            h.assertTrue(members.containsKey(id),"Public item has no Ponder association: "+id);
        }
        h.succeed();
    }
}
