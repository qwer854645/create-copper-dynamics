package dev.ccd.mixin.pnp33;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import de.devin.pipesnphysics.engine.core.*;
import de.devin.pipesnphysics.engine.flow.FlowSite;
import de.devin.pipesnphysics.engine.bridge.CoreGraphs;
import dev.ccd.content.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
@Pseudo @Mixin(targets="de.devin.pipesnphysics.engine.FluidPass",remap=false)
abstract class FlankMixin {
 @Shadow @Final private FlowSite site;
 @WrapOperation(method="assembleBranch",at=@At(value="INVOKE",target="Lde/devin/pipesnphysics/engine/core/PipeGeometry;adjacentCell(Lde/devin/pipesnphysics/engine/core/Graph;Lde/devin/pipesnphysics/engine/core/Edge;I)Lde/devin/pipesnphysics/engine/core/Cell;"))
 private Cell ccd$flank(Graph graph,Edge edge,int index,Operation<Cell> original){
  var actual=original.call(graph,edge,index);var node=graph.node(index);
  if(node.pumpFacing()==null||!(site instanceof WorldSiteAccessor world))return actual;
  var level=world.ccd$level();var pos=CoreGraphs.pos(node.pos());var state=level.getBlockState(pos);
  if(state.getBlock() instanceof TurningBoosterPumpBlock){
   var push=dev.ccd.compat.pnp.PnPCompat.push((com.simibubi.create.content.fluids.pump.PumpBlockEntity)level.getBlockEntity(pos));
   var pull=dev.ccd.compat.pnp.PnPCompat.pull(level,pos,push);
   if(actual.equals(CoreGraphs.cell(pos.relative(pull))))return CoreGraphs.cell(pos.relative(push.getOpposite()));
  }
  if(state.getBlock() instanceof OmniPumpBlock){
   var delta=CoreGraphs.pos(actual).subtract(pos);var side=net.minecraft.core.Direction.getNearest(delta.getX(),delta.getY(),delta.getZ());
   int mode=OmniPumpBlock.mode(state,side);
   return mode==OmniPumpBlock.OUTPUT?node.pushCell():mode==OmniPumpBlock.INPUT?node.pullCell():actual;
  }
  return actual;
 }
}
