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
    @GameTest(template="empty") public static void tankBurnerSupportsNativeArmAndBoilerButNotKeeperOrConductor(GameTestHelper h){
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
        h.assertTrue(!be.stockKeeper,"Tank burner became stock keeper");
        var ticker=(com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity)h.getBlockEntity(tickerPos);
        h.assertTrue(!ticker.isKeeperPresent(),"Ticker accepted tank burner as keeper");
        var interaction=com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour.REGISTRY.get(CopperDynamics.TANK_BURNER.get());
        h.assertTrue(!(interaction instanceof com.simibubi.create.api.behaviour.interaction.ConductorBlockInteractionBehavior),"Tank burner became train conductor");
        h.succeed();
    }
}
