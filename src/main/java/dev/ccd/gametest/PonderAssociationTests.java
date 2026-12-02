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
        var categories=Set.of(com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.FLUIDS,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.HIGH_LOGISTICS,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.KINETIC_APPLIANCES,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.REDSTONE,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.CREATIVE,
            com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.DISPLAY_SOURCES);
        var members=new HashMap<ResourceLocation,Set<ResourceLocation>>();
        var tags=(PonderTagRegistrationHelper<ResourceLocation>)Proxy.newProxyInstance(PonderTagRegistrationHelper.class.getClassLoader(),new Class<?>[]{PonderTagRegistrationHelper.class},(proxy,method,args)->{
            h.assertTrue(!method.getName().equals("registerTag"),"CCD must not create custom categories");
            if(method.getName().equals("addTagToComponent")){
                h.assertTrue(categories.contains((ResourceLocation)args[1]),"Unexpected non-native category");
                members.computeIfAbsent((ResourceLocation)args[0],k->new HashSet<>()).add((ResourceLocation)args[1]);
            }
            return null;
        });
        var plugin=new CCDPonderPlugin();plugin.registerTags(tags);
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
                if(!category.equals(com.simibubi.create.infrastructure.ponder.AllCreatePonderTags.DISPLAY_SOURCES))actual.add(category.getPath());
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
            if(Set.of("fluid_arm_cargo","incomplete_fluid_source_vault").contains(id.getPath()))continue;
            h.assertTrue(members.containsKey(id),"Public item has no Ponder association: "+id);
        }
        h.succeed();
    }
}
