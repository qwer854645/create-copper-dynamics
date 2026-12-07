package dev.ccd.logistics;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Plan browser ingredient requests against network stock without mutating either input. */
public final class FluidRecipeRequest {
    private FluidRecipeRequest() {}
    public static List<BigItemStack> plan(List<List<BigItemStack>> ingredients, List<BigItemStack> existing,
        InventorySummary stock, int requestedCrafts) {
        if(stock==null||requestedCrafts<=0||ingredients.isEmpty())return null;
        var result=new ArrayList<BigItemStack>();
        for(var entry:existing)result.add(new BigItemStack(entry.stack.copy(),entry.count));
        int completed=0;
        for(int craft=0;craft<Math.min(requestedCrafts,1000);craft++) {
            var next=new ArrayList<BigItemStack>();
            for(var entry:result)next.add(new BigItemStack(entry.stack.copy(),entry.count));
            boolean fits=true;
            for(var alternatives:ingredients) {
                BigItemStack selected=null;
                for(var candidate:alternatives) {
                    if(candidate.stack.isEmpty()||candidate.count<=0)continue;
                    int used=next.stream().filter(e->ItemStack.isSameItemSameComponents(e.stack,candidate.stack)).mapToInt(e->e.count).sum();
                    if((long)used+candidate.count<=stock.getCountOf(candidate.stack)){selected=candidate;break;}
                }
                if(selected==null){fits=false;break;}
                var chosen=selected;
                var match=next.stream().filter(e->ItemStack.isSameItemSameComponents(e.stack,chosen.stack)).findFirst();
                if(match.isPresent())match.get().count=Math.addExact(match.get().count,chosen.count);
                else next.add(new BigItemStack(chosen.stack.copyWithCount(1),chosen.count));
                if(next.size()>9){fits=false;break;}
            }
            if(!fits)break;
            result=next;completed++;
        }
        return completed==0?null:result;
    }
}
