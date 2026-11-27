package dev.ccd.client;

import com.simibubi.create.foundation.item.ItemDescription;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Rebuild on hover to reflect synchronized server settings and language changes. */
public final class SmartTankTooltip {
    private SmartTankTooltip() {}
    public static void modify(Item item, ItemTooltipEvent event) {
        String key = item.getDescriptionId() + ".tooltip";
        var builder = new ItemDescription.Builder(FontHelper.Palette.STANDARD_CREATE);
        builder.addSummary(I18n.get(key + ".summary", dev.ccd.CCDConfig.SMART_TANK_MAX_FLUIDS.get()));
        for (int i = 1; i < 100 && I18n.exists(key + ".condition" + i); i++)
            builder.addBehaviour(I18n.get(key + ".condition" + i), I18n.get(key + ".behaviour" + i));
        for (int i = 1; i < 100 && I18n.exists(key + ".control" + i); i++)
            builder.addAction(I18n.get(key + ".control" + i), I18n.get(key + ".action" + i));
        event.getToolTip().addAll(1, builder.build().getCurrentLines());
    }
}
