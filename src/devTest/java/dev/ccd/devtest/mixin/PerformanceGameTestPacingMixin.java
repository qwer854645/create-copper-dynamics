package dev.ccd.devtest.mixin;

import java.util.concurrent.locks.LockSupport;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GameTest normally runs without sleeping. Opt-in pacing lives outside the measured server work. */
@Mixin(GameTestServer.class)
abstract class PerformanceGameTestPacingMixin {
    @ModifyArg(method="startTests",at=@At(value="INVOKE",target="Lnet/minecraft/gametest/framework/StructureGridSpawner;<init>(Lnet/minecraft/core/BlockPos;IZ)V"),index=0)
    private BlockPos ccd$fixedBenchmarkOrigin(BlockPos randomOrigin) {
        return Boolean.getBoolean("ccd.perf.enabled") ? new BlockPos(0, -59, 0) : randomOrigin;
    }
    @Unique private static final boolean ccd$pace = Boolean.getBoolean("ccd.perf.enabled") && Boolean.getBoolean("ccd.perf.realtime");
    @Unique private long ccd$deadline;
    @Inject(method="waitUntilNextTick",at=@At("HEAD"))
    private void ccd$waitForBenchmarkTick(CallbackInfo ci) {
        if (!ccd$pace) return;
        if (!dev.ccd.gametest.PerformanceSuiteTests.running()) { ccd$deadline = 0; return; }
        long now = System.nanoTime();
        if (ccd$deadline == 0) ccd$deadline = now + 50_000_000L;
        while (now < ccd$deadline && !Thread.currentThread().isInterrupted()) {
            LockSupport.parkNanos(ccd$deadline - now);
            now = System.nanoTime();
        }
        ccd$deadline += 50_000_000L;
        // Do not manufacture a burst of catch-up ticks after a long pause.
        if (ccd$deadline < now) ccd$deadline = now + 50_000_000L;
    }
}
