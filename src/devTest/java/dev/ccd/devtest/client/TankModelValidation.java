package dev.ccd.devtest.client;

import dev.ccd.CopperDynamics;
import dev.ccd.content.HorizontalSmartTankBlock;
import dev.ccd.content.HorizontalSmartTankBlockEntity;
import dev.ccd.content.HorizontalTankWindows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Opt-in development check: -Dccd.validateTankModels=true. Never runs during normal play. */
@net.neoforged.fml.common.EventBusSubscriber(modid="ccd",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class TankModelValidation {
    private static boolean opening,ran;
    @net.neoforged.bus.api.SubscribeEvent
    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
        if(!Boolean.getBoolean("ccd.validateTankModels") || ran)return;
        var client=net.minecraft.client.Minecraft.getInstance();
        if(!opening && client.screen instanceof net.minecraft.client.gui.screens.TitleScreen){
            opening=true;client.createWorldOpenFlows().openWorld("ccd-ponder-rewrite-probe",()->{});return;
        }
        if(client.level==null || client.player==null)return;
        ran=true;
        var logger=org.slf4j.LoggerFactory.getLogger("CCD-Tank-Validation");
        var world=client.level;
        var pos=new BlockPos(client.player.getBlockX(),world.getMaxBuildHeight()-8,client.player.getBlockZ());
        var neighbour=pos.south();
        var old=world.getBlockState(pos);var oldNeighbour=world.getBlockState(neighbour);
        // Do not touch existing block entities in the copied test world.
        if(world.getBlockEntity(pos)!=null || world.getBlockEntity(neighbour)!=null){logger.error("Validation area occupied");client.stop();return;}
        try{
            int checked=0;
            var renderer=client.getBlockRenderer();
            for(var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z})
                for(var panel:HorizontalTankWindows.Panel.values())for(boolean negative:new boolean[]{false,true})for(boolean positive:new boolean[]{false,true}){
                    var state=CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,axis)
                        .setValue(HorizontalSmartTankBlock.PANEL,panel).setValue(HorizontalSmartTankBlock.NEGATIVE_END,negative)
                        .setValue(HorizontalSmartTankBlock.POSITIVE_END,positive);
                    world.setBlock(pos,state,3);
                    var model=renderer.getBlockModel(state);
                    var data=model.getModelData(world,pos,state,ModelData.EMPTY);
                    var quads=model.getQuads(state,null,RandomSource.create(0),data,null);
                    if(quads.isEmpty())throw new IllegalStateException("Empty model: "+state);
                    for(var quad:quads){
                        if(quad.getSprite().contents().name().getPath().equals("missingno"))throw new IllegalStateException("Missing sprite: "+state);
                        var vertices=quad.getVertices();int stride=vertices.length/4;
                        for(int vertex=0;vertex<4;vertex++)for(int component:new int[]{0,1,2,4,5})
                            if(!Float.isFinite(Float.intBitsToFloat(vertices[vertex*stride+component])))throw new IllegalStateException("Invalid baked vertex");
                    }
                    checked++;
                }
            var state=CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,Direction.Axis.X);
            world.setBlock(pos,state,3);world.setBlock(neighbour,state,3);
            var member=(HorizontalSmartTankBlockEntity)world.getBlockEntity(neighbour);
            var memberTag=member.saveWithFullMetadata(world.registryAccess());
            memberTag.put("Controller",net.minecraft.nbt.NbtUtils.writeBlockPos(pos));
            member.loadWithComponents(memberTag,world.registryAccess());
            var model=renderer.getBlockModel(state);
            int connected=model.getQuads(state,null,RandomSource.create(0),model.getModelData(world,pos,state,ModelData.EMPTY),null).size();
            world.setBlock(neighbour,Blocks.AIR.defaultBlockState(),3);
            int separated=model.getQuads(state,null,RandomSource.create(0),model.getModelData(world,pos,state,ModelData.EMPTY),null).size();
            if(connected>=separated)throw new IllegalStateException("Internal faces were not culled");
            var levelsType=Class.forName("dev.ccd.client.TankFluidLevels");
            var constructor=levelsType.getDeclaredConstructor();constructor.setAccessible(true);
            var levels=constructor.newInstance();
            var update=levelsType.getDeclaredMethod("update",java.util.List.class,double.class,long.class,float.class);update.setAccessible(true);
            var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,100);
            update.invoke(levels,java.util.List.of(water),1000d,0L,1f);
            float next=((float[])update.invoke(levels,java.util.List.of(water.copyWithAmount(900)),1000d,1L,1f))[0];
            if(next<=.1f || next>=.9f)throw new IllegalStateException("Fluid interpolation did not smooth change");
            logger.info("PASS variants={} culling={} -> {} interpolation={}",checked,connected,separated,next);
        }catch(Throwable error){logger.error("FAIL tank model validation",error);}
        finally{
            world.setBlock(pos,old,3);world.setBlock(neighbour,oldNeighbour,3);client.stop();
        }
    }
}
