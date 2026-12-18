package dev.ccd.mixin;

import dev.ccd.content.SprinklerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Continuous irrigation participates in vanilla farmland drying instead of racing random ticks. */
@Mixin(FarmBlock.class)
abstract class SprinklerFarmlandMixin {
    @Inject(method="isNearWater",at=@At("RETURN"),cancellable=true)
    private static void ccd$irrigation(LevelReader level,BlockPos pos,CallbackInfoReturnable<Boolean> cir) {
        if(cir.getReturnValue())return;
        var cursor=new BlockPos.MutableBlockPos();
        for(int y=-3;y<=SprinklerBlockEntity.DEPTH;y++)
            for(int x=-SprinklerBlockEntity.DEPTH;x<=SprinklerBlockEntity.DEPTH;x++)
                for(int z=-SprinklerBlockEntity.DEPTH;z<=SprinklerBlockEntity.DEPTH;z++) {
                    if(y!=0&&(Math.abs(x)>1||Math.abs(z)>1))continue;
                    if(y==0&&x!=0&&z!=0)continue;
                    cursor.setWithOffset(pos,x,y,z);
                    if(level.hasChunkAt(cursor)&&level.getBlockEntity(cursor) instanceof SprinklerBlockEntity sprinkler&&sprinkler.irrigates(pos)) {
                        cir.setReturnValue(true);return;
                    }
                }
    }
}
