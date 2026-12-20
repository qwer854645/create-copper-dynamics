package dev.ccd.mixin;

import dev.ccd.compat.VaultDisplayStorage;
import dev.ccd.content.FluidSourceVaultBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional Jade inspection bridge for multiblock shells without their own block entity. */
@Pseudo
@Mixin(targets="snownee.jade.util.CommonProxy",remap=false)
abstract class JadeVaultDisplayMixin {
    @Inject(method="getDefaultStorage",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$inspect(@Coerce Object accessor,@Coerce Object blockCapability,
        @Coerce Object entityCapability,CallbackInfoReturnable<Object> cir){
        if(blockCapability!=Capabilities.FluidHandler.BLOCK)return;
        try{
            var type=Class.forName("snownee.jade.api.BlockAccessor");
            if(!type.isInstance(accessor))return;
            var base=Class.forName("snownee.jade.api.Accessor");
            var level=(Level)base.getMethod("getLevel").invoke(accessor);
            var pos=(BlockPos)type.getMethod("getPosition").invoke(accessor);
            if(level.hasChunkAt(pos)&&level.getBlockState(pos).getBlock() instanceof FluidSourceVaultBlock)
                cir.setReturnValue(VaultDisplayStorage.snapshot(level,pos));
        }catch(ReflectiveOperationException error){throw new IllegalStateException("Jade vault inspection",error);}
    }
}
