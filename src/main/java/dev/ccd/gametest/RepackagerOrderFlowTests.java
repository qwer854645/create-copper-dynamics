package dev.ccd.gametest;

import com.simibubi.create.content.logistics.box.PackageItem;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.content.CompositePackageItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class RepackagerOrderFlowTests {
    @GameTest(template="empty") public static void completeMixedOrderCombinesMultipleFluidParcels(GameTestHelper h){
        var slots=new net.neoforged.neoforge.items.ItemStackHandler(PackageItem.SLOTS);
        slots.setStackInSlot(0,new ItemStack(Items.IRON_INGOT,8));
        var item=PackageItem.containing(slots);
        var water=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,1000));
        var lava=FluidPackageItem.containingFluid(new FluidStack(Fluids.LAVA,500));
        var helper=new dev.ccd.logistics.CompositeRepackageHelper(null);
        var parcels=java.util.List.of(item,water,lava);
        for(int i=0;i<parcels.size();i++){
            PackageItem.setOrder(parcels.get(i),731,0,true,i,i==2,null);
            h.assertTrue(helper.addPackageFragment(parcels.get(i))==(i==2?731:-1),"Mixed order completeness mismatch");
        }
        var result=helper.repack(731,h.getLevel().random);
        h.assertTrue(result.size()==1&&CompositePackageItem.isComposite(result.getFirst().stack),"No combined brass parcel");
        var box=result.getFirst().stack;
        h.assertTrue(PackageItem.getContents(box).getStackInSlot(0).getCount()==8,"Items lost");
        h.assertTrue(CompositePackageItem.fluids(box).stream().mapToInt(FluidStack::getAmount).sum()==1500,"Fluid lost");
        h.succeed();
    }
}
