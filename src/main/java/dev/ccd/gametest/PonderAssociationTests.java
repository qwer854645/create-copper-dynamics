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
        var categories=new HashSet<ResourceLocation>();
        var members=new HashMap<ResourceLocation,Set<ResourceLocation>>();
        var tagBuilder=(TagBuilder)Proxy.newProxyInstance(TagBuilder.class.getClassLoader(),new Class<?>[]{TagBuilder.class},
            (proxy,method,args)->method.getReturnType()==void.class?null:proxy);
        var tags=(PonderTagRegistrationHelper<ResourceLocation>)Proxy.newProxyInstance(PonderTagRegistrationHelper.class.getClassLoader(),new Class<?>[]{PonderTagRegistrationHelper.class},(proxy,method,args)->{
            if(method.getName().equals("registerTag")){categories.add((ResourceLocation)args[0]);return tagBuilder;}
            if(method.getName().equals("addTagToComponent"))members.computeIfAbsent((ResourceLocation)args[0],k->new HashSet<>()).add((ResourceLocation)args[1]);
            return null;
        });
        var plugin=new CCDPonderPlugin();plugin.registerTags(tags);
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
