package dev.ccd.mixin.pnp33;
import de.devin.pipesnphysics.engine.core.Graph;
import de.devin.pipesnphysics.engine.flow.*;
import de.devin.pipesnphysics.engine.bridge.CoreGraphs;
import dev.ccd.content.FlowMeterBlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="de.devin.pipesnphysics.engine.flow.FlowNetwork",remap=false)
abstract class FlowNetworkMixin {
 @Shadow @Final Graph graph;
 @Shadow @Final FlowSite site;
 @Inject(method="stampPumps",at=@At("TAIL"))
 private void ccd$measure(FlowLedger ledger,CallbackInfo ci){
  if(!(site instanceof WorldSiteAccessor world))return;
  for(var edge:graph.edges()){
   int moved=ledger.edgeMovedMb()[edge.index()];if(moved<=0)continue;
   for(var cell:edge.pipes())if(world.ccd$level().getBlockEntity(CoreGraphs.pos(cell)) instanceof FlowMeterBlockEntity meter)meter.recordTransfer(moved);
  }
 }
}
