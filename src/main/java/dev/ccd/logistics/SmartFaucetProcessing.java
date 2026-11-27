package dev.ccd.logistics;

import dev.ccd.content.SmartFaucetBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

/** Only CCD smart faucets can occupy the normally empty space immediately above an item handler. */
public final class SmartFaucetProcessing {
    private SmartFaucetProcessing() {}
    public static SmartFaucetBlockEntity above(BlockGetter world, BlockPos target) {
        BlockPos pos = target.above();
        if (!(world instanceof Level level) || !level.hasChunkAt(pos)) return null;
        return level.getBlockEntity(pos) instanceof SmartFaucetBlockEntity faucet ? faucet : null;
    }
}
