package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.logistics.FluidArmPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FluidArmOpenPortTests {
    @GameTest(template="empty") public static void tankBurnerUsesGenericReservoirPort(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.TANK_BURNER.get());
        var absolute=h.absolutePos(pos);
        h.assertTrue(h.getBlockEntity(pos) instanceof dev.ccd.api.OpenFluidPort,"Tank burner missing open port contract");
        h.assertTrue(FluidArmPoint.targetFace(h.getLevel(),absolute,Direction.EAST)==Direction.UP,"Port face not normalized");
        var handler=FluidArmPoint.interactionHandler(h.getLevel(),absolute,Direction.UP);
        h.assertTrue(handler!=null&&handler.getTankCapacity(0)==4000,"Reservoir port missing");
        h.assertTrue(handler.fill(new FluidStack(Fluids.WATER,1000),FluidAction.SIMULATE)==0,"Reservoir accepted non-fuel");
        h.assertTrue(handler.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE)==1000,"Reservoir rejected lava");
        h.assertTrue(handler.drain(1000,FluidAction.EXECUTE).getAmount()==1000,"Fuel-only native burner fallback intercepted reservoir extraction");
        h.succeed();
    }
    @GameTest(template="empty") public static void cauldronsUseNativeDiscreteFluidTransactions(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,net.minecraft.world.level.block.Blocks.CAULDRON);
        var absolute=h.absolutePos(pos);
        h.assertTrue(FluidArmPoint.canTarget(h.getLevel(),absolute),"Cauldron rejected");
        var handler=FluidArmPoint.interactionHandler(h.getLevel(),absolute,Direction.UP);
        h.assertTrue(handler!=null,"Native cauldron capability unavailable");
        h.assertTrue(handler.fill(new FluidStack(Fluids.WATER,1000),FluidAction.SIMULATE)==1000,"Cauldron fill simulation failed");
        h.assertTrue(h.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CAULDRON),"Simulation changed cauldron");
        handler.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
        handler=FluidArmPoint.interactionHandler(h.getLevel(),absolute,Direction.UP);
        h.assertTrue(handler.drain(1000,FluidAction.EXECUTE).getAmount()==1000,"Cauldron drain failed");
        h.assertTrue(h.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CAULDRON),"Cauldron not emptied");
        h.setBlock(pos,com.simibubi.create.AllBlocks.BASIN.get());
        h.assertTrue(FluidArmPoint.canTarget(h.getLevel(),absolute),"Tagged basin rejected");
        h.setBlock(pos,com.simibubi.create.AllBlocks.FLUID_TANK.get());
        h.assertTrue(dev.ccd.logistics.OpenFluidPorts.face(h.getLevel(),absolute)==null,"Closed tank classified as open");
        h.succeed();
    }
    @GameTest(template="empty") public static void openPortsAndFaucetRespectAccess(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        for(var block:java.util.List.of(CopperDynamics.BUFFER_PUMP.get(),CopperDynamics.COPPER_COLLECTION_GRATE.get())){
            h.setBlock(pos,block);
            var absolute=h.absolutePos(pos);
            h.assertTrue(FluidArmPoint.canTarget(h.getLevel(),absolute),"Open container rejected");
            h.assertTrue(FluidArmPoint.targetFace(h.getLevel(),absolute,Direction.EAST)==Direction.UP,"Wrong opening");
            var handler=FluidArmPoint.interactionHandler(h.getLevel(),absolute,Direction.UP);
            h.assertTrue(handler.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE)==1000,"Fill failed");
            h.assertTrue(handler.drain(1000,FluidAction.SIMULATE).getAmount()==1000,"Stationary extraction failed");
            h.assertTrue(FluidArmPoint.interactionHandler(h.getLevel(),absolute,Direction.EAST)==null,"Closed side exposed");
        }
        h.setBlock(pos.north(),com.simibubi.create.AllBlocks.FLUID_TANK.get());
        h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.absolutePos(pos.north()),null)
            .fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
        var state=CopperDynamics.FAUCET.get().defaultBlockState().setValue(dev.ccd.content.FaucetBlock.FACING,Direction.SOUTH);
        h.setBlock(pos,state);
        h.assertTrue(FluidArmPoint.interactionHandler(h.getLevel(),h.absolutePos(pos),Direction.DOWN)==null,"Closed faucet exposed");
        h.setBlock(pos,state.setValue(dev.ccd.content.FaucetBlock.OPEN,true));
        var outlet=FluidArmPoint.interactionHandler(h.getLevel(),h.absolutePos(pos),Direction.DOWN);
        h.assertTrue(outlet!=null&&outlet.drain(1000,FluidAction.SIMULATE).getAmount()==1000,"Open faucet cannot drain");
        h.assertTrue(outlet.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE)==0,"Faucet accepted reverse filling");
        h.succeed();
    }
}
