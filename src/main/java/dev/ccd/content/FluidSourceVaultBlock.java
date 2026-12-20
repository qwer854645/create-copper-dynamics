package dev.ccd.content;

import dev.ccd.CopperDynamics;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.LivingEntity;

public final class FluidSourceVaultBlock extends BaseEntityBlock implements com.simibubi.create.content.equipment.wrench.IWrenchable, com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation, com.simibubi.create.api.contraption.transformable.TransformableBlock {
    public static final ThreadLocal<Boolean> BATCH_RELOCATION=ThreadLocal.withInitial(()->false);
    @Override public BlockPos getInformationSource(Level level,BlockPos pos,BlockState state){return root(pos,state);}
    public static final IntegerProperty X=IntegerProperty.create("x",0,2),Y=IntegerProperty.create("y",0,2),Z=IntegerProperty.create("z",0,2);
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty UP=net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
    public static final com.mojang.serialization.MapCodec<FluidSourceVaultBlock> CODEC=simpleCodec(FluidSourceVaultBlock::new);
    public FluidSourceVaultBlock(Properties properties){super(properties.isRedstoneConductor((state,level,pos)->false));registerDefaultState(stateDefinition.any().setValue(X,1).setValue(Y,0).setValue(Z,1).setValue(UP,Direction.UP));}
    @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(X,Y,Z,UP);}
    public static BlockPos root(BlockPos pos,BlockState state){return pos.offset(1-state.getValue(X),1-state.getValue(Y),1-state.getValue(Z)).relative(state.getValue(UP).getOpposite());}
    /** Every exterior face shares the controller tank, including the top and bottom. */
    public static boolean isFluidPort(BlockPos pos,BlockState state,Direction side){
        int x=state.getValue(X),y=state.getValue(Y),z=state.getValue(Z);
        if(side==null)return x==0||x==2||y==0||y==2||z==0||z==2;
        return switch(side){
            case WEST->x==0;case EAST->x==2;
            case DOWN->y==0;case UP->y==2;
            case NORTH->z==0;case SOUTH->z==2;
        };
    }
    public static java.util.List<BlockPos> volume(BlockPos root){var result=new java.util.ArrayList<BlockPos>();for(int x=-1;x<=1;x++)for(int y=0;y<3;y++)for(int z=-1;z<=1;z++)result.add(root.offset(x,y,z));return result;}
    public static java.util.List<BlockPos> volume(BlockPos root,BlockState state){var result=new java.util.ArrayList<BlockPos>();var center=root.relative(state.getValue(UP));for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)result.add(center.offset(x,y,z));return result;}
    public static FluidSourceVaultBlockEntity controller(Level level,BlockPos pos){var state=level.getBlockState(pos);if(!(state.getBlock() instanceof FluidSourceVaultBlock))return null;var origin=root(pos,state);for(var part:volume(origin,state))if(!level.hasChunkAt(part)||!(level.getBlockState(part).getBlock() instanceof FluidSourceVaultBlock)||!root(part,level.getBlockState(part)).equals(origin))return null;return level.getBlockEntity(origin) instanceof FluidSourceVaultBlockEntity be?be:null;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return root(pos,state).equals(pos)?new FluidSourceVaultBlockEntity(pos,state):null;}
    @Override public BlockState transform(BlockState state,com.simibubi.create.content.contraptions.StructureTransform transform){
        var offset=new net.minecraft.world.phys.Vec3(state.getValue(X)-1,state.getValue(Y)-1,state.getValue(Z)-1);
        var rotated=transform.applyWithoutOffsetUncentered(offset);
        var up=transform.rotateFacing(transform.mirrorFacing(state.getValue(UP)));
        return state.setValue(X,(int)Math.round(rotated.x)+1).setValue(Y,(int)Math.round(rotated.y)+1).setValue(Z,(int)Math.round(rotated.z)+1).setValue(UP,up);
    }
    @Override public BlockState rotate(BlockState state,Rotation rotation){
        return transform(state,new com.simibubi.create.content.contraptions.StructureTransform(BlockPos.ZERO,Direction.Axis.Y,rotation,Mirror.NONE));
    }
    @Override public BlockState mirror(BlockState state,Mirror mirror){
        return transform(state,new com.simibubi.create.content.contraptions.StructureTransform(BlockPos.ZERO,Direction.Axis.Y,Rotation.NONE,mirror));
    }
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){return FluidSourceVaultShapes.get(state);}
    @Override public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){return FluidSourceVaultShapes.get(state);}
    @Override public int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return 0;}
    @Override public boolean propagatesSkylightDown(BlockState state,BlockGetter level,BlockPos pos){return true;}
    @Override public net.minecraft.world.InteractionResult onSneakWrenched(BlockState state,net.minecraft.world.item.context.UseOnContext context){
        if(!context.getLevel().isClientSide){
            var level=context.getLevel();var pos=context.getClickedPos();
            // Match native IWrenchable before touching any structure or cargo.
            if(net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(
                level,pos,level.getBlockState(pos),context.getPlayer())).isCanceled())return net.minecraft.world.InteractionResult.SUCCESS;
            if(level.getBlockState(pos)!=state)return net.minecraft.world.InteractionResult.PASS;
            var origin=root(pos,state);
            if(context.getLevel().getBlockEntity(origin) instanceof FluidSourceVaultBlockEntity be){
                var stack=be.removalItem();boolean previous=be.creativeRemoval;be.creativeRemoval=true;
                if(!level.destroyBlock(pos,false)){
                    be.creativeRemoval=previous;
                    return net.minecraft.world.InteractionResult.FAIL;
                }
                if(context.getPlayer()!=null)net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(context.getPlayer(),stack);else Block.popResource(context.getLevel(),pos,stack);
                com.simibubi.create.content.equipment.wrench.IWrenchable.playRemoveSound(level,pos);
            }
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }
    @Override public net.minecraft.world.InteractionResult onWrenched(BlockState state,net.minecraft.world.item.context.UseOnContext context){return net.minecraft.world.InteractionResult.SUCCESS;}
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
        if(level.isClientSide)return;
        for(var part:volume(pos))if(!part.equals(pos))level.setBlock(part,defaultBlockState().setValue(X,part.getX()-pos.getX()+1).setValue(Y,part.getY()-pos.getY()).setValue(Z,part.getZ()-pos.getZ()+1),3);
        if(level.getBlockEntity(pos) instanceof FluidSourceVaultBlockEntity be)be.restore(stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag());
        // Shell capabilities depend on the complete structure, not just this shell's state.
        // Earlier placement notifications may have cached null while other parts were absent.
        for(var part:volume(pos))level.invalidateCapabilities(part);
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&!level.isClientSide&&!moving&&!BATCH_RELOCATION.get()){
            var origin=root(pos,state);
            if(level.getBlockEntity(origin) instanceof FluidSourceVaultBlockEntity be&&!be.dismantling){
                be.dismantling=true;var item=be.removalItem();
                // Complete the bounded 3x3x3 removal across chunk boundaries.
                // Unloaded shells have no entity to clean themselves up later.
                for(var part:volume(origin,state)){
                    if(part.equals(pos))continue;
                    var partState=level.getBlockState(part);
                    if(partState.getBlock()==this&&root(part,partState).equals(origin))
                        level.setBlock(part,Blocks.AIR.defaultBlockState(),3);
                }
                if(!be.creativeRemoval)Block.popResource(level,pos,item);
            }
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public BlockState playerWillDestroy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.player.Player player){var be=controller(level,pos);if(be!=null)be.creativeRemoval=player.isCreative();return super.playerWillDestroy(level,pos,state,player);}
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
        if(stack.is(net.neoforged.neoforge.common.Tags.Items.TOOLS_WRENCH)
            || stack.copyWithCount(1).getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM)==null)
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Consume container clicks outside creative mode, without falling through to bucket placement.
        if(!player.isCreative())return net.minecraft.world.ItemInteractionResult.SUCCESS;
        var be=controller(level,pos);if(be==null)return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!isFluidPort(pos,state,hit.getDirection()))return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var inventory=player.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.ENTITY);
        if(inventory==null)return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Native stowing preserves the untouched containers in a stacked input,
        // handles a full player inventory, and retains creative-mode containers.
        var container=stack.copyWithCount(1).getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
        boolean filled=false;
        for(int slot=0;slot<container.getTanks();slot++)if(!container.getFluidInTank(slot).isEmpty()){filled=true;break;}
        if(stack.getItem() instanceof CopperBucketItem&&player.isShiftKeyDown())filled=false;
        var result=filled
            ?net.neoforged.neoforge.fluids.FluidUtil.tryEmptyContainerAndStow(stack,be.tank,inventory,Integer.MAX_VALUE,player,!level.isClientSide)
            :net.neoforged.neoforge.fluids.FluidUtil.tryFillContainerAndStow(stack,be.tank,inventory,Integer.MAX_VALUE,player,!level.isClientSide);
        if(!result.isSuccess())return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!level.isClientSide)player.setItemInHand(hand,result.getResult());
        return net.minecraft.world.ItemInteractionResult.SUCCESS;
    }
}
