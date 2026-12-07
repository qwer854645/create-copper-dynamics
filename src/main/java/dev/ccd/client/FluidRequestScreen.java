package dev.ccd.client;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;
import java.util.List;

public final class FluidRequestScreen {
    private FluidRequestScreen() {}
    public static boolean stage(StockKeeperRequestScreen screen,List<List<BigItemStack>> ingredients,int crafts,boolean execute) {
        var stock=screen.getMenu().contentHolder.getLastClientsideStockSnapshotAsSummary();
        var plan=dev.ccd.logistics.FluidRecipeRequest.plan(ingredients,screen.itemsToOrder,stock,crafts);
        if(plan==null)return false;
        if(execute){
            screen.itemsToOrder.clear();screen.itemsToOrder.addAll(plan);
            screen.searchBox.setValue("");screen.refreshSearchNextTick=true;
        }
        return true;
    }
}
