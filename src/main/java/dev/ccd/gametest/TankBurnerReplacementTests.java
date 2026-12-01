package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.TankBlazeBurnerBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class TankBurnerReplacementTests {
    @GameTest(template="empty") public static void tankBurnerRolesRetainReservoirAndFuelAfterAssembly(GameTestHelper h){
        var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);
        h.setBlock(pos,CopperDynamics.TANK_BURNER.get());
        var be=(TankBlazeBurnerBlockEntity)h.getBlockEntity(pos);
        be.tank.setFluid(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA,1750));
        var registries=h.getLevel().registryAccess();var tag=be.saveWithFullMetadata(registries);
        tag.putInt("burnTimeRemaining",1234);tag.putInt("fuelLevel",1);tag.putBoolean("Goggles",true);tag.putBoolean("TrainHat",true);
        be.loadWithComponents(tag,registries);
        try{
            var contraption=new com.simibubi.create.content.contraptions.bearing.BearingContraption(false,Direction.UP);
            h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Tank burner capture failed");
            contraption.getStorage().initialize();
            var actor=contraption.getActors().stream().filter(pair->pair.getLeft().state().is(CopperDynamics.TANK_BURNER.get())).findFirst();
            h.assertTrue(actor.isPresent(),"Burner was not registered as moving actor");
            contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var restored=com.simibubi.create.content.contraptions.Contraption.fromNBT(h.getLevel(),contraption.writeNBT(registries,false),false);
            restored.addBlocksToWorld(h.getLevel(),new com.simibubi.create.content.contraptions.StructureTransform(absolute,Direction.Axis.Y,net.minecraft.world.level.block.Rotation.CLOCKWISE_90,net.minecraft.world.level.block.Mirror.NONE));
            var actual=(TankBlazeBurnerBlockEntity)h.getBlockEntity(pos);
            h.assertTrue(actual.tank.getFluidAmount()==1750&&actual.tank.getFluid().getFluid()==net.minecraft.world.level.material.Fluids.LAVA,"Assembly changed reservoir");
            h.assertTrue(actual.getRemainingBurnTime()==1234&&actual.goggles&&actual.hat,"Assembly lost fuel or cosmetics");
            h.succeed();
        }catch(com.simibubi.create.content.contraptions.AssemblyException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void tankBurnerSupportsNativeArmBoilerKeeperAndConductor(GameTestHelper h){
        var pos=new BlockPos(3,2,3);h.setBlock(pos,CopperDynamics.TANK_BURNER.get());
        var be=(TankBlazeBurnerBlockEntity)h.getBlockEntity(pos);var absolute=h.absolutePos(pos);
        var pointType=new com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes.BlazeBurnerType();
        h.assertTrue(pointType.canCreatePoint(h.getLevel(),absolute,h.getBlockState(pos)),"Native arm rejected tank burner");
        var point=pointType.createPoint(h.getLevel(),absolute,h.getBlockState(pos));
        var fuel=new ItemStack(net.minecraft.world.item.Items.COAL);
        h.assertTrue(point.insert(null,fuel,true).isEmpty()&&be.getRemainingBurnTime()==0,"Arm simulation changed fuel");
        h.assertTrue(point.insert(null,fuel,false).isEmpty()&&be.getRemainingBurnTime()>0,"Native arm fuel insertion failed");
        h.assertTrue(com.simibubi.create.AllTags.AllBlockTags.PASSIVE_BOILER_HEATERS.matches(be.getBlockState()),"Tank burner missing native heat-source tag");
        for(var heat:BlazeBurnerBlock.HeatLevel.values()){
            var state=be.getBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL,heat);
            float expected=com.simibubi.create.api.boiler.BoilerHeater.BLAZE_BURNER.getHeat(h.getLevel(),absolute,state);
            h.assertTrue(com.simibubi.create.api.boiler.BoilerHeater.findHeat(h.getLevel(),absolute,state)==expected,"Boiler heat differs from native: "+heat);
            h.assertTrue(com.simibubi.create.content.processing.basin.BasinBlockEntity.getHeatLevelOf(state)==heat,"Basin did not recognize native heat level: "+heat);
        }
        var tickerPos=pos.east();h.setBlock(tickerPos,com.simibubi.create.AllBlocks.STOCK_TICKER.getDefaultState());
        be.lazyTick();
        h.assertTrue(be.stockKeeper,"Tank burner did not become stock keeper");
        var ticker=(com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity)h.getBlockEntity(tickerPos);
        h.assertTrue(ticker.isKeeperPresent(),"Ticker rejected tank burner as keeper");
        var interaction=com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour.REGISTRY.get(CopperDynamics.TANK_BURNER.get());
        h.assertTrue(interaction instanceof com.simibubi.create.api.behaviour.interaction.ConductorBlockInteractionBehavior,"Tank burner missing train conductor behaviour");
        var conductor=(com.simibubi.create.api.behaviour.interaction.ConductorBlockInteractionBehavior)interaction;
        for(var heat:BlazeBurnerBlock.HeatLevel.values())h.assertTrue(conductor.isValidConductor(be.getBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL,heat))==(heat!=BlazeBurnerBlock.HeatLevel.NONE),"Conductor heat check differs from native");
        h.assertTrue(com.simibubi.create.api.behaviour.movement.MovementBehaviour.REGISTRY.get(CopperDynamics.TANK_BURNER.get()) instanceof dev.ccd.content.TankBurnerMovementBehaviour,"Missing native moving burner animation");
        h.setBlock(tickerPos,net.minecraft.world.level.block.Blocks.AIR);be.lazyTick();
        h.assertTrue(!be.stockKeeper,"Keeper flag retained after ticker removal");
        h.succeed();
    }
}
