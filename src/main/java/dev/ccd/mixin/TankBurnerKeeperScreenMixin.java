package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.state.BlockState;
import net.createmod.catnip.render.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StockKeeperRequestScreen.class)
abstract class TankBurnerKeeperScreenMixin {
    @WrapOperation(method="renderBg",at=@At(value="INVOKE",target="Lnet/createmod/catnip/render/CachedBuffers;partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/createmod/catnip/render/SuperByteBuffer;"))
    private SuperByteBuffer ccd$keeperCage(PartialModel model,BlockState state,Operation<SuperByteBuffer> original){
        return state.getBlock() instanceof dev.ccd.content.TankBlazeBurnerBlock?CachedBuffers.block(state):original.call(model,state);
    }
}
