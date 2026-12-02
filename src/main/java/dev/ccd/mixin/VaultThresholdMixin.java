package dev.ccd.mixin;

import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;
import dev.ccd.compat.VaultStockObservation;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ThresholdSwitchBlockEntity.class)
abstract class VaultThresholdMixin {
    @Unique private IFluidHandler ccd$vaultStock(){
        var sensor=(ThresholdSwitchBlockEntity)(Object)this;
        return VaultStockObservation.at(sensor.getLevel(),sensor.getBlockPos().relative(
            ThresholdSwitchBlock.getTargetDirection(sensor.getBlockState())));
    }
    @Redirect(method={"updateCurrentLevel","getTypeOfCurrentTarget"},at=@At(value="INVOKE",target="Lcom/simibubi/create/foundation/blockEntity/behaviour/inventory/TankManipulationBehaviour;hasInventory()Z"))
    private boolean ccd$observeShell(TankManipulationBehaviour behaviour){
        return ccd$vaultStock()!=null||behaviour.hasInventory();
    }
    @Redirect(method="updateCurrentLevel",at=@At(value="INVOKE",target="Lcom/simibubi/create/foundation/blockEntity/behaviour/inventory/TankManipulationBehaviour;getInventory()Ljava/lang/Object;"))
    private Object ccd$controllerStock(TankManipulationBehaviour behaviour){
        var view=ccd$vaultStock();return view!=null?view:behaviour.getInventory();
    }
}
