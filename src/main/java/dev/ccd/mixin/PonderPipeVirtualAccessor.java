package dev.ccd.mixin;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SmartBlockEntity.class)
public interface PonderPipeVirtualAccessor {
    @Accessor("virtualMode") void ccd$setVirtualMode(boolean virtual);
}
