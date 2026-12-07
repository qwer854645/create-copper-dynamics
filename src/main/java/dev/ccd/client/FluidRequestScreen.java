package dev.ccd.client;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;
import java.util.List;

public final class FluidRequestScreen {
    private static final java.util.Map<StockKeeperRequestScreen,java.util.List<com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry>> RECIPES = new java.util.WeakHashMap<>();
    private FluidRequestScreen() {}
    public static boolean stage(StockKeeperRequestScreen screen,List<List<BigItemStack>> ingredients,int crafts,boolean execute) {
        var stock=screen.getMenu().contentHolder.getLastClientsideStockSnapshotAsSummary();
        var plan=dev.ccd.logistics.FluidRecipeRequest.plan(ingredients,screen.itemsToOrder,stock,crafts);
        if(plan==null)return false;
        if(execute){
            var previous=screen.itemsToOrder;
            for(int craft=0;craft<Math.min(crafts,1000);craft++){
                var next=dev.ccd.logistics.FluidRecipeRequest.plan(ingredients,previous,stock,1);
                if(next==null)break;
                var added=new java.util.ArrayList<BigItemStack>();
                for(var entry:next){
                    int before=previous.stream().filter(e->net.minecraft.world.item.ItemStack.isSameItemSameComponents(e.stack,entry.stack)).mapToInt(e->e.count).sum();
                    if(entry.count>before)added.add(new BigItemStack(entry.stack.copy(),entry.count-before));
                }
                dev.ccd.logistics.FluidRecipePatterns.append(
                    RECIPES.computeIfAbsent(screen,ignored->new java.util.ArrayList<>()), added);
                previous=next;
            }
            screen.itemsToOrder.clear();screen.itemsToOrder.addAll(plan);
            screen.searchBox.setValue("");screen.refreshSearchNextTick=true;
        }
        return true;
    }
    public static com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts context(
        StockKeeperRequestScreen screen,com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts original) {
        var recorded=RECIPES.remove(screen);
        if(recorded==null||recorded.isEmpty())return original;
        var remaining=new com.simibubi.create.content.logistics.packager.InventorySummary();
        for(var entry:original.stacks())remaining.add(entry.stack,entry.count);
        var valid=new java.util.ArrayList<com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry>();
        valid.addAll(original.orderedCrafts());
        for(var craft:original.orderedCrafts())for(var entry:craft.pattern().stacks())
            remaining.add(entry.stack,-Math.multiplyExact(entry.count,craft.count()));
        for(var craft:recorded){
            int count = craft.count();
            for (var entry : craft.pattern().stacks())
                count = Math.min(count, remaining.getCountOf(entry.stack) / entry.count);
            if (count <= 0) continue;
            for(var entry:craft.pattern().stacks())remaining.add(entry.stack,-Math.multiplyExact(entry.count,count));
            valid.add(new com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry(craft.pattern(),count));
        }
        return valid.isEmpty()?original:new com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts(original.orderedStacks(),valid);
    }
}
