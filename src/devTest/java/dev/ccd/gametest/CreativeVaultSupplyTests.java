package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.world.item.ItemStack;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class CreativeVaultSupplyTests {
    @GameTest(template="empty",timeoutTicks=180) public static void creativeChocolateFillsVaultDirectAndThroughPipe(GameTestHelper h){
        var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        var roots=java.util.List.of(new BlockPos(4,2,3),new BlockPos(4,2,8));
        for(int i=0;i<roots.size();i++){
            var root=roots.get(i);h.setBlock(root,block);block.setPlacedBy(h.getLevel(),h.absolutePos(root),h.getBlockState(root),null,new ItemStack(block));
            var source=root.west(i==0?2:3);
            h.setBlock(source,CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState().setValue(CreativeDeliveryTankBlock.FACING,Direction.EAST));
            if(i==1)h.setBlock(source.east(),com.simibubi.create.AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X));
            h.runAfterDelay(10,()->((CreativeDeliveryTankBlockEntity)h.getBlockEntity(source)).select(new FluidStack(com.simibubi.create.AllFluids.CHOCOLATE.get(),1000)));
        }
        h.runAfterDelay(80,()->{
            h.assertTrue(FluidSourceVaultBlockEntity.eligible(com.simibubi.create.AllFluids.CHOCOLATE.get()),"Chocolate not eligible by native tag");
            for(int i=0;i<roots.size();i++){
                var vault=(FluidSourceVaultBlockEntity)h.getBlockEntity(roots.get(i));
                var pipe=i==1?com.simibubi.create.content.fluids.FluidPropagator.getPipe(h.getLevel(),h.absolutePos(roots.get(i).west(2))):null;
                h.assertTrue(vault.tank.getFluidAmount()>0,"Chocolate not delivered, path="+i+" pipe="+(pipe==null?null:pipe.getConnection(Direction.EAST))+" shellCap="+com.simibubi.create.content.fluids.FluidPropagator.hasFluidCapability(h.getLevel(),h.absolutePos(roots.get(i).west()),Direction.WEST));
                h.assertTrue(vault.tank.getFluid().getFluid()==com.simibubi.create.AllFluids.CHOCOLATE.get(),"Wrong fluid delivered");
            }h.succeed();
        });
    }
}
