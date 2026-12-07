package dev.ccd.logistics;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class FluidRecipePatterns {
    private FluidRecipePatterns() {}

    public static void append(List<CraftingEntry> crafts, List<BigItemStack> pattern) {
        if (!crafts.isEmpty()) {
            int lastIndex = crafts.size() - 1;
            var last = crafts.get(lastIndex);
            if (same(last.pattern().stacks(), pattern)) {
                crafts.set(lastIndex, new CraftingEntry(last.pattern(), Math.addExact(last.count(), 1)));
                return;
            }
        }
        var copy = pattern.stream().map(entry -> new BigItemStack(entry.stack.copy(), entry.count)).toList();
        crafts.add(new CraftingEntry(new PackageOrder(copy), 1));
    }

    private static boolean same(List<BigItemStack> first, List<BigItemStack> second) {
        if (first.size() != second.size()) return false;
        for (int index = 0; index < first.size(); index++) {
            var a = first.get(index);
            var b = second.get(index);
            if (a.count != b.count || !ItemStack.isSameItemSameComponents(a.stack, b.stack)) return false;
        }
        return true;
    }
}
