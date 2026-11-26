package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.content.FluidRepackagerBlockEntity;
import dev.ccd.content.CompositePackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class DirectRepackagerMachineTests {
    @GameTest(template="empty") public static void realRearBarrelCombinesTwoParcels(GameTestHelper h){
        var pos=new BlockPos(2,2,2);var rear=pos.north();
        h.setBlock(rear,Blocks.BARREL);
        h.setBlock(pos,CopperDynamics.FLUID_REPACKAGER.get().defaultBlockState().setValue(PackagerBlock.FACING,Direction.SOUTH));
        h.runAfterDelay(3,()->{
            var inventory=(IItemHandlerModifiable)h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,h.absolutePos(rear),null);
            inventory.setStackInSlot(0,FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,1000)));
            inventory.setStackInSlot(1,FluidPackageItem.containingFluid(new FluidStack(Fluids.LAVA,1000)));
            var be=(FluidRepackagerBlockEntity)h.getBlockEntity(pos);
            be.attemptToSend(null);
            h.assertTrue(CompositePackageItem.isComposite(be.heldBox),"Real machine did not output brass parcel");
            h.assertTrue(CompositePackageItem.fluids(be.heldBox).stream().mapToInt(FluidStack::getAmount).sum()==2000,"Wrong combined fluid amount");
            h.assertTrue(inventory.getStackInSlot(0).isEmpty()&&inventory.getStackInSlot(1).isEmpty(),"Inputs remained");
            h.succeed();
        });
    }
}
