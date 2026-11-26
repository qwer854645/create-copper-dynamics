package dev.ccd.api;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Implement on a block entity to expose a handheld/arm opening, not a pipe capability. */
public interface OpenFluidPort {
    Direction openFluidFace();
    IFluidHandler openFluidHandler();
}
