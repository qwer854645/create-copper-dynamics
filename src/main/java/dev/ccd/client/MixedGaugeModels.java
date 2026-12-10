package dev.ccd.client;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import dev.ccd.content.FluidGaugeBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.neoforged.neoforge.client.model.data.ModelProperty;

public final class MixedGaugeModels {
    public static final ModelProperty<Integer> FLUID_MASK=new ModelProperty<>();
    private MixedGaugeModels() {}
    public static int mask(BlockAndTintGetter world,BlockPos pos) {
        if(!(world.getBlockEntity(pos) instanceof FactoryPanelBlockEntity host))return 0;
        int mask=0;
        for(var slot:PanelSlot.values())if(host.panels.get(slot) instanceof FluidGaugeBehaviour)mask|=1<<slot.ordinal();
        return mask;
    }
}
