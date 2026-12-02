package dev.ccd.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.neoforged.neoforge.fluids.FluidStack;

/** Shared names for fluid identities, containers and selection screens. */
public final class FluidNames {
    private FluidNames() {}
    public static Component name(FluidStack fluid) {
        var base=fluid.getHoverName();
        var potion=fluid.get(DataComponents.POTION_CONTENTS);
        if(potion==null)return base;
        var result=base.copy();boolean first=true;
        for(var effect:potion.getAllEffects()) {
            result.append(first?" — ":", ");first=false;
            result.append(Component.translatable(effect.getDescriptionId()));
            if(effect.getAmplifier()>0)result.append(" ").append(Component.translatable("potion.potency."+effect.getAmplifier()));
            if(!effect.getEffect().value().isInstantenous()) {
                int seconds=Math.max(0,effect.getDuration()/20);
                result.append(" (").append(effect.isInfiniteDuration()?Component.translatable("effect.duration.infinite"):
                    Component.literal(String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60))).append(")");
            }
        }
        return result;
    }
}
