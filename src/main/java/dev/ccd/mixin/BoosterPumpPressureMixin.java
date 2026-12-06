package dev.ccd.mixin;

import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import dev.ccd.CCDConfig;
import dev.ccd.content.BoosterPumpBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Keep the native graph walk and branch distribution; change only CCD's range and pressure inputs. */
@Mixin(PumpBlockEntity.class)
abstract class BoosterPumpPressureMixin {
    @WrapOperation(method = "distributePressureTo", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/fluids/pump/PumpBlockEntity;getSpeed()F"))
    private float ccd$manualPumpSpeed(PumpBlockEntity pump, Operation<Float> operation) {
        float original = operation.call(pump);
        return pump instanceof dev.ccd.content.PortablePumpBaseBlockEntity reciprocating
            ? reciprocating.pumpingSpeed() : original;
    }
    @WrapOperation(method = "distributePressureTo", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/fluids/FluidPropagator;getPumpRange()I"))
    private int ccd$boosterRange(Operation<Integer> operation) {
        int original = operation.call();
        if((Object)this instanceof dev.ccd.logistics.NativeEndpointPump pump)return pump.range();
        if ((Object)this instanceof dev.ccd.content.PortablePumpBaseBlockEntity pump) return pump.targetRange();
        return (Object) this instanceof BoosterPumpBlockEntity ? CCDConfig.boosterRange(original) : original;
    }

    @WrapOperation(method = "distributePressureTo", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(F)F"))
    private float ccd$boosterPressure(float rpm, Operation<Float> operation) {
        float original = operation.call(rpm);
        if ((Object)this instanceof dev.ccd.content.PortablePumpBaseBlockEntity pump) return pump.flowPressure();
        return (Object) this instanceof BoosterPumpBlockEntity
            ? original * CCDConfig.PUMP_PRESSURE_MULTIPLIER.get().floatValue() : original;
    }
}
