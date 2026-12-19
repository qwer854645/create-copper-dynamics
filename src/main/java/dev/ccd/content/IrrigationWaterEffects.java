package dev.ccd.content;

import net.minecraft.world.entity.LivingEntity;

/** Water contact only: never marks the entity as submerged or changes its movement state. */
public final class IrrigationWaterEffects {
    private IrrigationWaterEffects() {}

    public static void apply(LivingEntity entity) {
        entity.clearFire();
        if (entity.level().isClientSide() || !entity.isAlive() || entity.isSpectator() || !entity.isSensitiveToWater()) return;
        var data = entity.getPersistentData();
        long now = entity.level().getGameTime();
        // Match vanilla water-sensitive damage; overlapping irrigators share a single pulse.
        String key = "CCDIrrigationWaterDamage";
        if (data.contains(key) && now - data.getLong(key) < 10) return;
        data.putLong(key, now);
        entity.hurt(entity.damageSources().drown(), 1.0F);
    }
}
