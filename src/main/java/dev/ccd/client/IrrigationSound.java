package dev.ccd.client;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Short, quiet water accents, shared by nearby irrigators rather than stacked per machine. */
public final class IrrigationSound {
    private static final Map<Level,Map<BlockPos,Long>> RECENT = new WeakHashMap<>();
    private IrrigationSound() {}
    public static void tick(Level level,Vec3 position) {
        var player=net.minecraft.client.Minecraft.getInstance().player;
        if(player==null||player.distanceToSqr(position)>64)return;
        long now=level.getGameTime();
        var recent=RECENT.computeIfAbsent(level,ignored->new HashMap<>());
        recent.entrySet().removeIf(entry->now-entry.getValue()>=24);
        for(var pos:recent.keySet())if(Vec3.atCenterOf(pos).distanceToSqr(position)<64)return;
        recent.put(BlockPos.containing(position),now);
        level.playLocalSound(position.x,position.y,position.z,SoundEvents.WATER_AMBIENT,SoundSource.BLOCKS,.12f,1.35f,false);
    }
}
