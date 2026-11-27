package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.ccd.logistics.SmartFaucetProcessing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep native locking, processing callbacks and output handling; add only CCD's adjacent faucet. */
@Mixin(com.simibubi.create.content.kinetics.belt.transport.BeltInventory.class)
abstract class SmartFaucetBeltMixin {
    @WrapOperation(method="getBeltProcessingAtSegment", at=@At(value="INVOKE", target=
        "Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;get(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;"))
    private BlockEntityBehaviour ccd$adjacentProcessor(BlockGetter world, BlockPos lookup, BehaviourType<?> type,
        Operation<BlockEntityBehaviour> original) {
        if (type == BeltProcessingBehaviour.TYPE) {
            var faucet = SmartFaucetProcessing.above(world, lookup.below(2));
            if (faucet != null) return faucet.getBehaviour(BeltProcessingBehaviour.TYPE);
        }
        return original.call(world, lookup, type);
    }

    @WrapOperation(method="handleBeltProcessingAndCheckIfRemoved", at=@At(value="INVOKE", target=
        "Lcom/simibubi/create/content/kinetics/belt/behaviour/BeltProcessingBehaviour;isBlocked(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean ccd$faucetDoesNotBlockItself(BlockGetter world, BlockPos target, Operation<Boolean> original) {
        return SmartFaucetProcessing.above(world, target) == null && original.call(world, target);
    }
}
