package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.OmniPumpBlock;
import dev.ccd.content.OmniPumpBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.world.level.material.Fluids;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class OmniPumpTests {
    @GameTest(template="empty") public static void nativeStructureTransformsRemapEveryConfiguredFace(GameTestHelper h){
        var state=transformFixture();
        for(var axis:Direction.Axis.values())for(var rotation:net.minecraft.world.level.block.Rotation.values())for(var mirror:net.minecraft.world.level.block.Mirror.values()){
            var transform=new com.simibubi.create.content.contraptions.StructureTransform(BlockPos.ZERO,axis,rotation,mirror);
            var actual=transform.apply(state);
            for(var side:Direction.values()){
                var target=transform.rotateFacing(transform.mirrorFacing(side));
                h.assertTrue(OmniPumpBlock.mode(actual,target)==OmniPumpBlock.mode(state,side),"Configured port lost: "+axis+"/"+rotation+"/"+mirror+"/"+side);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void nativeContraptionRoundTripKeepsOmniPumpPorts(GameTestHelper h){
        var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);var state=transformFixture();h.setBlock(pos,state);
        try{
            var contraption=new com.simibubi.create.content.contraptions.bearing.BearingContraption(false,Direction.UP);
            h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Omni pump capture failed");
            contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var restored=com.simibubi.create.content.contraptions.Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
            var transform=new com.simibubi.create.content.contraptions.StructureTransform(absolute,Direction.Axis.X,net.minecraft.world.level.block.Rotation.CLOCKWISE_90,net.minecraft.world.level.block.Mirror.NONE);
            restored.addBlocksToWorld(h.getLevel(),transform);
            var actual=h.getBlockState(pos);var block=CopperDynamics.OMNI_PUMP.get();
            for(var side:Direction.values()){
                var target=transform.rotateFacing(side);
                h.assertTrue(OmniPumpBlock.mode(actual,target)==OmniPumpBlock.mode(state,side),"Disassembly left a port on its old face");
                h.assertTrue(block.hasShaftTowards(h.getLevel(),absolute,actual,target)==(OmniPumpBlock.mode(state,side)==OmniPumpBlock.SHAFT),"Shaft did not follow rotation");
            }
            h.succeed();
        }catch(com.simibubi.create.content.contraptions.AssemblyException error){throw new RuntimeException(error);}
    }
    private static net.minecraft.world.level.block.state.BlockState transformFixture(){
        return CopperDynamics.OMNI_PUMP.get().defaultBlockState()
            .setValue(OmniPumpBlock.PORTS.get(Direction.WEST),OmniPumpBlock.INPUT)
            .setValue(OmniPumpBlock.PORTS.get(Direction.NORTH),OmniPumpBlock.OUTPUT)
            .setValue(OmniPumpBlock.PORTS.get(Direction.SOUTH),OmniPumpBlock.INPUT)
            .setValue(OmniPumpBlock.PORTS.get(Direction.UP),OmniPumpBlock.SHAFT);
    }
    @GameTest(template="empty") public static void cyclesOnlyClickedFace(GameTestHelper h){
        var pos=new BlockPos(2,2,2);var block=CopperDynamics.OMNI_PUMP.get();h.setBlock(pos,block.defaultBlockState());
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(AllBlocks.ANDESITE_CASING.get()));
        for(var face:Direction.values()){
            var absolute=h.absolutePos(pos);var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absolute),face,absolute,false);
            var context=new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            for(int expected:new int[]{1,2,3,0}){
                block.onWrenched(h.getBlockState(pos),context);
                h.assertTrue(OmniPumpBlock.mode(h.getBlockState(pos),face)==expected,"Incorrect mode cycle");
                for(var other:Direction.values())if(other!=face)h.assertTrue(OmniPumpBlock.mode(h.getBlockState(pos),other)==0,"Changed another face");
                var pump=(OmniPumpBlockEntity)h.getBlockEntity(pos);
                h.assertTrue(pump.getBehaviour(com.simibubi.create.content.fluids.FluidTransportBehaviour.TYPE).canHaveFlowToward(pump.getBlockState(),face)==(expected==1||expected==2),"Wrong fluid capability mode");
                h.assertTrue(block.hasShaftTowards(h.getLevel(),absolute,h.getBlockState(pos),face)==(expected==3),"Wrong shaft face");
            }
        }
        player.getInventory().clearContent();h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=120) public static void configuredPumpTransfersThroughPipes(GameTestHelper h){
        var pos=new BlockPos(3,2,2);var sourcePos=pos.west(2);var sinkPos=pos.east(2);
        h.setBlock(sourcePos,AllBlocks.FLUID_TANK.getDefaultState());h.setBlock(sinkPos,AllBlocks.FLUID_TANK.getDefaultState());
        h.setBlock(pos.west(),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X));
        h.setBlock(pos.east(),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X));
        h.setBlock(pos,CopperDynamics.OMNI_PUMP.get().defaultBlockState().setValue(OmniPumpBlock.PORTS.get(Direction.WEST),1).setValue(OmniPumpBlock.PORTS.get(Direction.EAST),2).setValue(OmniPumpBlock.PORTS.get(Direction.UP),3));
        var pump=(OmniPumpBlockEntity)h.getBlockEntity(pos);
        h.runAfterDelay(10,()->{
            ((FluidTankBlockEntity)h.getBlockEntity(sourcePos)).getTankInventory().fill(new FluidStack(Fluids.WATER,dev.ccd.compat.pnp.PnPCompat.active()?8000:1000),FluidAction.EXECUTE);
            pump.setSpeed(64);pump.onSpeedChanged(0);
        });
        h.runAfterDelay(60,()->{
            var sink=(FluidTankBlockEntity)h.getBlockEntity(sinkPos);var source=(FluidTankBlockEntity)h.getBlockEntity(sourcePos);
            h.assertTrue(sink.getTankInventory().getFluidAmount()>0,"Pump did not transfer through native pipes; buffer="+0+" source="+source.getTankInventory().getFluidAmount());
            int pipeContents=dev.ccd.compat.pnp.PnPCompat.active()?dev.ccd.compat.pnp.PnPCompat.stored(h.getLevel(),h.absolutePos(pos.west()))+dev.ccd.compat.pnp.PnPCompat.stored(h.getLevel(),h.absolutePos(pos.east())):0;
            h.assertTrue(source.getTankInventory().getFluidAmount()+sink.getTankInventory().getFluidAmount()+0+pipeContents==(dev.ccd.compat.pnp.PnPCompat.active()?8000:1000),"Fluid was lost or duplicated");
            pump.setSpeed(0);pump.onSpeedChanged(64);
            h.runAfterDelay(5,()->{
                int amount=source.getTankInventory().getFluidAmount();
                h.runAfterDelay(10,()->{h.assertTrue(source.getTankInventory().getFluidAmount()==amount,"Stopped pump still supplies fluid");h.succeed();});
            });
        });
    }
}
