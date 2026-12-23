package dev.ccd.client.ponder;

import com.google.gson.*;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Native Ponder playback of the user's exported scene data; no Ponderer runtime dependency. */
public final class ImportedPonderScenes {
    private ImportedPonderScenes() {}
    private static BlockPos pos(JsonObject j,String key){var a=j.getAsJsonArray(key);return new BlockPos(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt());}
    private static Vec3 vector(JsonObject j,String key){var a=j.getAsJsonArray(key);return new Vec3(a.get(0).getAsDouble(),a.get(1).getAsDouble(),a.get(2).getAsDouble());}
    private static String str(JsonObject j,String key,String fallback){return j.has(key)?j.get(key).getAsString():fallback;}
    private static int num(JsonObject j,String key,int fallback){return j.has(key)?j.get(key).getAsInt():fallback;}
    private static String english(JsonElement value){
        if(value==null)return "";
        if(value.isJsonPrimitive())return value.getAsString();
        var j=value.getAsJsonObject();return str(j,"en_us",str(j,"zh_cn",""));
    }
    private static BlockState properties(BlockState state,JsonObject properties){
        if(properties!=null)for(var entry:properties.entrySet()){
            var property=state.getBlock().getStateDefinition().getProperty(entry.getKey());
            if(property!=null)state=set(state,property,entry.getValue().getAsString());
        }
        return state;
    }
    private static <T extends Comparable<T>> BlockState set(BlockState state,Property<T> property,String value){return property.getValue(value).map(v->state.setValue(property,v)).orElse(state);}
    private static CompoundTag clean(String snbt){
        try{
            // The export used an optional snow medium; use CCD's registered
            // equivalent when that provider is absent.
            if(!BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse("createcraftedbeginning:slush")))
                snbt=snbt.replace("createcraftedbeginning:slush","ccd:powder_snow");
            var tag=TagParser.parseTag(snbt);
            for(var key:List.of("id","x","y","z","Source","Network","Owner","ConnectedToExtraKinetics"))tag.remove(key);
            cleanLocations(tag);return tag;
        }catch(Exception error){throw new IllegalArgumentException("Invalid exported Ponder NBT",error);}
    }
    private static void cleanLocations(CompoundTag tag){
        tag.remove("Location");
        for(var key:new ArrayList<>(tag.getAllKeys()))if(tag.get(key) instanceof CompoundTag nested)cleanLocations(nested);
    }
    private static void patch(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,CompoundTag data){
        syncState(s,p);
        s.world().modifyBlockEntityNBT(u.select().position(p),BlockEntity.class,tag->tag.merge(data.copy()),true);
        boolean scriptedFlow=false;
        for(var direction:Direction.values())if(data.getCompound(direction.getName()).contains("Flow"))scriptedFlow=true;
        if(scriptedFlow)s.world().modifyBlockEntity(p,com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity.class,be->{
            if(!(be.getBlockState().getBlock() instanceof com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock))return;
            // Ponder's virtual transport executes server propagation and can erase
            // a scripted stream in an intentionally incomplete demonstration network.
            // Keep native client interpolation/rendering without simulating supply.
            ((dev.ccd.mixin.PonderPipeVirtualAccessor)be).ccd$setVirtualMode(false);
            var registries=be.getLevel().registryAccess();var tag=be.saveWithFullMetadata(registries);
            tag.merge(data.copy());be.readClient(tag,registries);
        });
        if(data.contains("MistActive"))s.world().modifyBlockEntity(p,dev.ccd.content.FluidAtomizerBlockEntity.class,be->{
            // Mist state and processing particles are synchronized client fields;
            // ordinary NBT loading deliberately clears them.
            var registries=be.getLevel().registryAccess();var tag=be.saveWithFullMetadata(registries);
            tag.merge(data.copy());be.readClient(tag,registries);
        });
    }
    private static void syncState(CreateSceneBuilder s,BlockPos p){
        s.addInstruction(scene->{
            var world=scene.getWorld();var be=world.getBlockEntity(p);
            if(be!=null){
                var state=world.getBlockState(p);
                if(!be.getType().isValid(state))throw new IllegalStateException("Imported Ponder entity does not match block at "+p+": "+state);
                be.setBlockState(state);
            }
            scene.forEach(net.createmod.ponder.api.element.WorldSectionElement.class,section->section.queueRedraw());
        });
    }
    private static void releaseSections(CreateSceneBuilder s,Selection selection){
        // One block must have one visible section owner. Otherwise loading a second
        // structure over an existing one renders the same position twice.
        s.addInstruction(scene->scene.forEach(net.createmod.ponder.api.element.WorldSectionElement.class,section->{
            // Ponder retains empty/uninitialized sections during playback and seek.
            // erase() requires a selection; isEmpty() is the native null-safe guard.
            if(!section.isEmpty()){section.erase(selection);section.queueRedraw();}
        }));
    }
    private static void replace(CreateSceneBuilder s,BlockPos p,BlockState state){
        replace(s,p,state,false);
    }
    private static void replace(CreateSceneBuilder s,BlockPos p,BlockState state,boolean spawnParticles){
        // Ponder keeps virtual entities separately from block states. Replacing a
        // different block must not leave a valve/pipe behaviour on the new state.
        s.addInstruction(scene->{
            var world=scene.getWorld();
            // Exported external drive cogs sit outside the 5x5 baseplate.
            // Native replacement instructions skip positions outside the bounds.
            world.setBounds(net.createmod.catnip.math.BBHelper.encapsulate(world.getBounds(),p));
            var old=world.getBlockEntity(p);
            // Native replacement particles use the old state. A newly appearing
            // cog replaces air, so emit fragments of the incoming block instead.
            if(spawnParticles&&world.getBlockState(p).isAir())world.addBlockDestroyEffects(p,state);
            if(old!=null&&(!world.getBlockState(p).is(state.getBlock())||!old.getType().isValid(state)))world.removeBlockEntity(p);
        });
        s.world().setBlock(p,state,spawnParticles);
        syncState(s,p);
    }
    public static void play(SceneBuilder builder,SceneBuildingUtil u,String name){
        JsonObject data;
        var id=ResourceLocation.fromNamespaceAndPath("ccd","ponder/imported/"+name+".json");
        try(var stream=net.minecraft.client.Minecraft.getInstance().getResourceManager().open(id);
            var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){data=JsonParser.parseReader(reader).getAsJsonObject();}
        catch(Exception error){throw new IllegalStateException("Cannot load imported scene "+id,error);}
        var s=new CreateSceneBuilder(builder);s.title(data.get("id").getAsString(),english(data.get("title")));s.configureBasePlate(0,0,5);
        for(var value:data.getAsJsonArray("steps")){
            var step=value.getAsJsonObject();
            if(step.has("attachKeyFrame")&&step.get("attachKeyFrame").getAsBoolean())s.addKeyframe();
            switch(str(step,"type","")){
                case "show_structure"->{
                    // Bind only the base layout. An everywhere selection would also
                    // reveal every subsequently inserted structure before its entrance.
                    var selection=u.select().fromTo(0,0,0,4,0,4);
                    if(str(step,"structure","").equals("ccd:imported/flow_meter"))selection=selection.add(u.select().position(2,1,2));
                    s.addInstruction(new net.createmod.ponder.foundation.instruction.DisplayWorldSectionInstruction(15,Direction.UP,selection,null));
                }
                case "idle"->s.idle(num(step,"duration",20));
                case "set_flow_rate"->{
                    var p=pos(step,"blockPos");
                    int rate=Math.max(0,num(step,"rate",0));
                    // Visible Ponder sections tick the meter's native client-side
                    // dial interpolation; only the server measurement is scripted.
                    s.world().modifyBlockEntity(p,dev.ccd.content.FlowMeterBlockEntity.class,meter->meter.flowRate=rate);
                }
                case "text"->{
                    var text=s.overlay().showText(num(step,"duration",60)).text(english(step.get("text")));
                    if(str(step,"color","").equals("red"))text.colored(PonderPalette.RED);
                    if(step.has("point"))text.pointAt(vector(step,"point"));
                    if(step.has("placeNearTarget")&&step.get("placeNearTarget").getAsBoolean())text.placeNearTarget();
                }
                case "show_controls"->{
                    var control=s.overlay().showControls(vector(step,"point"),Pointing.DOWN,num(step,"duration",40));
                    if(str(step,"action","").equals("right"))control.rightClick();
                    if(step.has("item"))control.withItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(step.get("item").getAsString()))));
                }
                case "highlight_section"->{var p=pos(step,"blockPos");s.overlay().showOutline(switch(str(step,"color","")){case "red"->PonderPalette.RED;case "input"->PonderPalette.BLUE;default->PonderPalette.GREEN;},
                    str(step,"id","highlight"),u.select().fromTo(p,step.has("blockPos2")?pos(step,"blockPos2"):p),num(step,"duration",40));}
                case "toggle_redstone_power"->{var p=pos(step,"blockPos");s.world().toggleRedstonePower(u.select().fromTo(p,step.has("blockPos2")?pos(step,"blockPos2"):p));}
                case "set_block","replace_blocks"->{
                    var state=properties(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(step.get("block").getAsString())).defaultBlockState(),step.getAsJsonObject("blockProperties"));
                    var p=pos(step,"blockPos");
                    if(str(step,"type","").equals("set_block"))releaseSections(s,u.select().fromTo(p,step.has("blockPos2")?pos(step,"blockPos2"):p));
                    for(var at:BlockPos.betweenClosed(p,step.has("blockPos2")?pos(step,"blockPos2"):p)){
                        replace(s,at.immutable(),state,step.has("spawnParticles")&&step.get("spawnParticles").getAsBoolean());
                        if(step.has("nbt"))patch(s,u,at.immutable(),clean(step.get("nbt").getAsString()));
                    }
                    if(str(step,"type","").equals("set_block")){
                        var selection=u.select().fromTo(p,step.has("blockPos2")?pos(step,"blockPos2"):p);
                        if(str(step,"entranceAnimation","").equals("none")||step.has("immediateDisplay")&&step.get("immediateDisplay").getAsBoolean())
                            s.world().showIndependentSectionImmediately(selection);
                        else s.world().showSection(selection,Direction.byName(str(step,"direction","down")));
                    }
                }
                case "modify_block_entity_nbt"->{
                    var p=pos(step,"blockPos");
                    for(var at:BlockPos.betweenClosed(p,step.has("blockPos2")?pos(step,"blockPos2"):p)){
                        s.world().modifyBlock(at.immutable(),state->properties(state,step.getAsJsonObject("blockProperties")),false);
                        patch(s,u,at.immutable(),clean(str(step,"nbt","{}")));
                    }
                }
                case "destroy_block"->{var p=pos(step,"blockPos");for(var at:BlockPos.betweenClosed(p,step.has("blockPos2")?pos(step,"blockPos2"):p))replace(s,at.immutable(),Blocks.AIR.defaultBlockState());}
                case "show_extra_structure"->extra(s,u,step);
                default->throw new IllegalArgumentException("Unsupported exported step: "+step);
            }
        }
        s.markAsFinished();
    }
    private static void extra(CreateSceneBuilder s,SceneBuildingUtil u,JsonObject step){
        var positions=new ArrayList<BlockPos>();
        for(var value:step.getAsJsonArray("blocks"))positions.add(pos(value.getAsJsonObject(),"pos"));
        Selection occupied=u.select().position(positions.getFirst());
        for(int i=1;i<positions.size();i++)occupied=occupied.add(u.select().position(positions.get(i)));
        releaseSections(s,occupied);
        for(var value:step.getAsJsonArray("blocks")){
            var block=value.getAsJsonObject();var p=pos(block,"pos");
            var rotation=Rotation.values()[num(block,"rotation",0)/90];
            var state=properties(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block.get("block").getAsString())).defaultBlockState(),block.getAsJsonObject("properties")).rotate(rotation);
            replace(s,p,state);patch(s,u,p,clean(block.get("nbt").getAsString()));
        }
        String animation=str(step,"entranceAnimation","none");
        if(animation.equals("none")){s.world().showIndependentSectionImmediately(occupied);return;}
        int axis=switch(animation){case "east","west"->0;case "north","south"->2;default->1;};
        var groups=new TreeMap<Integer,List<BlockPos>>();
        for(var p:positions)groups.computeIfAbsent(animation.equals("simultaneous")?0:axis==0?p.getX():axis==1?p.getY():p.getZ(),k->new ArrayList<>()).add(p);
        var ordered=new ArrayList<>(groups.values());if(List.of("down","south","west").contains(animation))Collections.reverse(ordered);
        var direction=Direction.byName(str(step,"direction","down"));
        for(var group:ordered){
            // Native sections preserve layer order and the exported inter-layer cadence.
            Selection selection=u.select().position(group.getFirst());
            for(int i=1;i<group.size();i++)selection=selection.add(u.select().position(group.get(i)));
            s.addInstruction(new net.createmod.ponder.foundation.instruction.DisplayWorldSectionInstruction(
                num(step,"entranceDuration",20),direction,selection,null));
            if(!animation.equals("simultaneous"))s.idle(num(step,"entranceInterval",1));
        }
    }
}
