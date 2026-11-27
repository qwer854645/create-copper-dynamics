package dev.ccd.mixin;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FactoryPanelScreen.class)
public interface FactoryPanelScreenAccessor {
    @Accessor("sendReset") boolean ccd$isResetting();
}
