package dev.ccd.mixin;

import com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemDrainBlockEntity.class)
public interface ItemDrainAccessor {
    @Accessor("internalTank") SmartFluidTankBehaviour ccd$internalTank();
    @Accessor("internalTank") void ccd$internalTank(SmartFluidTankBehaviour tank);
    @Accessor("itemHandlers") java.util.Map<Direction,com.simibubi.create.content.fluids.drain.ItemDrainItemHandler> ccd$itemHandlers();
}
