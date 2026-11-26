package dev.ccd.gametest;

import com.simibubi.create.content.logistics.box.PackageItem;
import dev.ccd.content.CompositePackageItem;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.logistics.DirectFluidPacking;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class DirectFluidPackingTests {
    @GameTest(template="empty") public static void directPackingPreservesOrderFragmentsAndContents(GameTestHelper h){
        var inventory=new ItemStackHandler(9);
        inventory.setStackInSlot(0,FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,4000)));
        inventory.setStackInSlot(1,FluidPackageItem.containingFluid(new FluidStack(Fluids.LAVA,1000)));
        inventory.setStackInSlot(2,new ItemStack(Items.IRON_INGOT,12));
        var contents=new ItemStackHandler(PackageItem.SLOTS);contents.setStackInSlot(0,new ItemStack(Items.GOLD_INGOT,4));
        inventory.setStackInSlot(3,PackageItem.containing(contents));
        var order=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,500));
        PackageItem.setOrder(order,42,0,true,0,false,null);inventory.setStackInSlot(4,order);
        var plan=DirectFluidPacking.plan(inventory);
        h.assertTrue(plan!=null&&CompositePackageItem.isComposite(plan.output()),"No direct brass output");
        h.assertTrue(DirectFluidPacking.execute(inventory,plan,stack->{throw new AssertionError("Unexpected recovery");}),"Execution failed");
        h.assertTrue(ItemStack.matches(inventory.getStackInSlot(4),order),"Order fragment consumed");
        h.assertTrue(CompositePackageItem.fluids(plan.output()).stream().mapToInt(FluidStack::getAmount).sum()==5000,"Fluid volume changed");
        var items=PackageItem.getContents(plan.output());int total=0;
        for(int i=0;i<items.getSlots();i++)total+=items.getStackInSlot(i).getCount();
        h.assertTrue(total==4,"Packaged item count changed");
        h.assertTrue(inventory.getStackInSlot(2).is(Items.IRON_INGOT)&&inventory.getStackInSlot(2).getCount()==12,"Loose items consumed");
        h.assertTrue(DirectFluidPacking.plan(inventory)==null,"Order fragment entered direct packing");
        h.succeed();
    }
    @GameTest(template="empty") public static void directPackingRespectsCapacityAndAddresses(GameTestHelper h){
        var inventory=new ItemStackHandler(4);
        for(int i=0;i<3;i++){
            var parcel=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,4000));
            PackageItem.addAddress(parcel,i==1?"Other":"Workshop");inventory.setStackInSlot(i,parcel);
        }
        inventory.setStackInSlot(3,FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,1000)));
        var plan=DirectFluidPacking.plan(inventory);
        h.assertTrue(plan.inputs().size()==2,"Different addresses or overflowing fluid combined");
        h.assertTrue(CompositePackageItem.fluids(plan.output()).getFirst().getAmount()==8000,"Capacity not respected");
        h.assertTrue(PackageItem.getAddress(plan.output()).equals("Workshop"),"Address lost");
        inventory.setStackInSlot(0,ItemStack.EMPTY);
        h.assertTrue(!DirectFluidPacking.execute(inventory,plan,stack->{}),"Changed inventory accepted");
        h.assertTrue(inventory.getStackInSlot(2).getCount()==1,"Failed preflight consumed inputs");
        h.succeed();
    }
}
