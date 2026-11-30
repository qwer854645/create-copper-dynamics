package dev.ccd.client;

import com.simibubi.create.content.fluids.tank.FluidTankCTBehaviour;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

/** Native tank connectivity and connected textures, with CCD's brass outer and inner materials. */
public final class SmartFluidTankModels {
    private static final FluidTankCTBehaviour BEHAVIOUR = new FluidTankCTBehaviour(
        shift("fluid_tank"), shift("fluid_tank_top"), shift("fluid_tank_inner"));

    private static CTSpriteShiftEntry shift(String name) {
        var base = ResourceLocation.fromNamespaceAndPath("ccd", "block/smart_fluid_tank/" + name);
        return CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, base, base.withSuffix("_connected"));
    }

    public static void registerModels() {} // Register sprite shifts before atlas loading.
    public static BakedModel wrap(BakedModel original) { return new TankModel(original, BEHAVIOUR); }
    public static BakedModel wrapHorizontal(BakedModel original) {
        return new TankModel(original,new FluidTankCTBehaviour(shift("fluid_tank"),shift("fluid_tank_top"),shift("fluid_tank_inner")) {
            @Override public CTSpriteShiftEntry getShift(net.minecraft.world.level.block.state.BlockState state,
                net.minecraft.core.Direction face,net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
                // Create's Base.getDataType queries getShift with a null sprite
                // while gathering CT model data, before any face texture is selected.
                if(sprite != null) {
                    var side=shift("fluid_tank");var end=shift("fluid_tank_top");
                    if(sprite==side.getOriginal())return side;
                     if(sprite==end.getOriginal())return end;
                     var inner=shift("fluid_tank_inner");
                     if(sprite==inner.getOriginal())return inner;
                    return null;
                }
                return face.getAxis()==state.getValue(dev.ccd.content.HorizontalSmartTankBlock.AXIS)?shift("fluid_tank_top"):shift("fluid_tank");
            }
            private boolean rotatedSide(net.minecraft.world.level.block.state.BlockState state,net.minecraft.core.Direction face){
                var axis=state.getValue(dev.ccd.content.HorizontalSmartTankBlock.AXIS);
                return face.getAxis()!=axis && (face.getAxis().isHorizontal() || axis==net.minecraft.core.Direction.Axis.X);
            }
            @Override protected net.minecraft.core.Direction getUpDirection(net.minecraft.world.level.BlockAndTintGetter world,
                net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state,
                net.minecraft.core.Direction face){
                if(!rotatedSide(state,face))return super.getUpDirection(world,pos,state,face);
                var right=super.getRightDirection(world,pos,state,face);
                return face.getAxisDirection()==net.minecraft.core.Direction.AxisDirection.POSITIVE?right.getOpposite():right;
            }
            @Override protected net.minecraft.core.Direction getRightDirection(net.minecraft.world.level.BlockAndTintGetter world,
                net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state,
                net.minecraft.core.Direction face){
                if(!rotatedSide(state,face))return super.getRightDirection(world,pos,state,face);
                // Create applies the face sign and DOWN correction in buildContext.
                var up=super.getUpDirection(world,pos,state,face);
                return face.getAxisDirection()==net.minecraft.core.Direction.AxisDirection.POSITIVE
                    ?up:up.getOpposite();
            }
        });
    }
    /** Native FluidTankModel-style culling, expressed for either main connection axis. */
    private static final class TankModel extends CTModel {
        private static final net.neoforged.neoforge.client.model.data.ModelProperty<java.util.Set<net.minecraft.core.Direction>> CULLED=
            new net.neoforged.neoforge.client.model.data.ModelProperty<>();
        TankModel(BakedModel original,com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour behaviour){super(original,behaviour);}
        @Override protected net.neoforged.neoforge.client.model.data.ModelData.Builder gatherModelData(
            net.neoforged.neoforge.client.model.data.ModelData.Builder builder,net.minecraft.world.level.BlockAndTintGetter world,
            net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state,
            net.neoforged.neoforge.client.model.data.ModelData data){
            super.gatherModelData(builder,world,pos,state,data);
            var culled=java.util.EnumSet.noneOf(net.minecraft.core.Direction.class);
            if(world.getBlockEntity(pos) instanceof dev.ccd.content.SmartFluidTankBlockEntity tank){
                for(var face:net.minecraft.core.Direction.values()){
                    if(face.getAxis()==tank.getMainConnectionAxis())continue;
                    var neighbourPos=pos.relative(face);
                    if(world.getBlockState(neighbourPos).is(state.getBlock())
                        && com.simibubi.create.api.connectivity.ConnectivityHandler.isConnected(world,pos,neighbourPos))culled.add(face);
                }
            }
            return builder.with(CULLED,culled);
        }
        @Override public java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(
            net.minecraft.world.level.block.state.BlockState state,net.minecraft.core.Direction side,net.minecraft.util.RandomSource random,
            net.neoforged.neoforge.client.model.data.ModelData data,net.minecraft.client.renderer.RenderType renderType){
            if(side!=null)return java.util.List.of();
            var result=new java.util.ArrayList<net.minecraft.client.renderer.block.model.BakedQuad>();
            var culled=data.get(CULLED);
            for(var face:net.minecraft.core.Direction.values())
                if(culled==null||!culled.contains(face))result.addAll(super.getQuads(state,face,random,data,renderType));
            result.addAll(super.getQuads(state,null,random,data,renderType));
            return result;
        }
    }
}
