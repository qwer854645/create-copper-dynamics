package dev.ccd.compat.ccb;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import dev.ccd.logistics.CompositeRepackageHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** CCB has already validated the full order and separated gas-only fragments here. */
public final class CCBFluidRepackageHelper extends PackageRepackageHelper {
    private final java.util.Map<Integer,List<ItemStack>> inputs=new HashMap<>();
    @Override public int addPackageFragment(ItemStack box){
        int order=PackageItem.getOrderId(box);
        inputs.computeIfAbsent(order,key->new ArrayList<>()).add(box.copy());return order;
    }
    @Override public void clear(){super.clear();inputs.clear();}
    @Override public List<BigItemStack> repack(int order,RandomSource random){
        var boxes=inputs.get(order);if(boxes==null)return List.of();
        if(boxes.stream().anyMatch(box->!dev.ccd.compat.CCBPackageCompat.validFluidCargo(box)))return List.of();
        if(!dev.ccd.compat.CCBPackageCompat.validRepackInputs(order,boxes))return List.of();
        if(boxes.stream().anyMatch(dev.ccd.compat.CCBPackageCompat::hasCrafts))
            return dev.ccd.compat.CCBPackageCompat.preserveRecipeOrder(boxes);
        var helper=new CompositeRepackageHelper(null);int completed=-1;
        for(int i=0;i<boxes.size();i++){
            var copy=boxes.get(i).copy();
            if(!dev.ccd.compat.CCBPackageCompat.fluids(copy).isEmpty()){
                copy=dev.ccd.compat.CCBPackageCompat.fluidAndItems(copy);
                if(copy.isEmpty())return List.of();
            }
            // Gas-only fragments may have owned the original final index. Build an
            // internal complete fluid/item suborder without altering original inputs.
            PackageItem.setOrder(copy,order,0,true,i,i==boxes.size()-1,PackageItem.getOrderContext(copy));
            completed=helper.addPackageFragment(copy);
        }
        return completed==order?helper.repack(order,random):List.of();
    }
}
