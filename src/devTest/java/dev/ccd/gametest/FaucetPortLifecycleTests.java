package dev.ccd.gametest;

import dev.ccd.*;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FaucetPortLifecycleTests {
    @GameTest(template="empty") public static void cachedFaucetResolvesRotatedSourceAndRejectsRemovedOwner(GameTestHelper h){
        var pos=new BlockPos(3,2,3);
        h.setBlock(pos.north(),com.simibubi.create.AllBlocks.FLUID_TANK.get());
        h.setBlock(pos.west(),com.simibubi.create.AllBlocks.FLUID_TANK.get());
        var first=(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity)h.getBlockEntity(pos.north());
        var second=(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity)h.getBlockEntity(pos.west());
        first.getTankInventory().fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
        second.getTankInventory().fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE);
        h.setBlock(pos,CopperDynamics.FAUCET.get().defaultBlockState().setValue(FaucetBlock.FACING,Direction.SOUTH).setValue(FaucetBlock.OPEN,true));
        var faucet=(FaucetBlockEntity)h.getBlockEntity(pos);var port=faucet.armOutlet();
        h.assertTrue(port!=null&&port.drain(100,FluidAction.SIMULATE).getFluid()==Fluids.WATER,"Faucet fixture missing water");
        h.setBlock(pos,h.getBlockState(pos).setValue(FaucetBlock.FACING,Direction.EAST));faucet.refreshBlockState();
        h.assertTrue(port.drain(100,FluidAction.EXECUTE).getFluid()==Fluids.LAVA,"Cached faucet still used old source after rotation");
        h.assertTrue(first.getTankInventory().getFluidInTank(0).getAmount()==1000,"Rotation drained old source");
        var setting=CCDFeatures.CONTENT.get("faucet");boolean before=setting.get();
        try{
            setting.set(false);setting.clearCache();
            h.assertTrue(port.drain(100,FluidAction.EXECUTE).isEmpty(),"Disabled faucet still drained");
            setting.set(true);setting.clearCache();h.setBlock(pos,Blocks.AIR);
            h.assertTrue(port.drain(100,FluidAction.EXECUTE).isEmpty(),"Removed faucet still drained");
        }finally{setting.set(before);setting.clearCache();}h.succeed();
    }
}
