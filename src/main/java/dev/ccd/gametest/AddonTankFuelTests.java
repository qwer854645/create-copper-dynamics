package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.TankBlazeBurnerBlockEntity;
import dev.ccd.compat.AdditionLiquidFuelCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class AddonTankFuelTests {
    @GameTest(template="empty") public static void releasedCcaAndDieselFuelBurnInTank(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("createaddition")&&!net.neoforged.fml.ModList.get().isLoaded("createdieselgenerators")){h.succeed();return;}
        int cca=0,diesel=0,hot=0;var pos=new BlockPos(3,2,3);
        for(var fluid:BuiltInRegistries.FLUID){
            var id=BuiltInRegistries.FLUID.getKey(fluid);
            if(!id.getNamespace().equals("createaddition")&&!id.getNamespace().equals("createdieselgenerators"))continue;
            if(fluid instanceof net.minecraft.world.level.material.FlowingFluid flowing&&fluid!=flowing.getSource())continue;
            var stack=new FluidStack(fluid,1000);var fuel=dev.ccd.compat.TankLiquidFuels.find(stack);
            if(fuel==null)fuel=AdditionLiquidFuelCompat.find(h.getLevel(),stack);
            if(fuel==null)continue;
            h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);h.setBlock(pos,CopperDynamics.TANK_BURNER.get());
            var be=(TankBlazeBurnerBlockEntity)h.getBlockEntity(pos);var port=be.openFluidHandler();
            h.assertTrue(port.fill(stack,FluidAction.SIMULATE)==1000&&be.tank.isEmpty(),"Simulation changed tank: "+id);
            h.assertTrue(port.fill(stack,FluidAction.EXECUTE)==1000,"Fuel rejected: "+id);
            be.tick();
            h.assertTrue(be.tank.getFluidAmount()==1000-fuel.amount(),"Incorrect fuel amount: "+id);
            h.assertTrue(be.getRemainingBurnTime()==fuel.ticks(),"Incorrect burn duration: "+id);
            var expected=fuel.superheated()?com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING:com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED;
            h.assertTrue(be.getHeatLevelFromBlock()==expected,"Incorrect fuel heat: "+id);
            if(fuel.superheated()){
                var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());
                tag.putInt("fuelLevel",1);tag.putInt("burnTimeRemaining",9000);
                be.loadWithComponents(tag,h.getLevel().registryAccess());
                be.tick();
                h.assertTrue(be.getRemainingBurnTime()==fuel.ticks(),"Ordinary burn time converted into free superheat: "+id);
            }
            if(id.getNamespace().equals("createaddition"))cca++;else diesel++;
            if(fuel.superheated())hot++;
            org.slf4j.LoggerFactory.getLogger("CCD-Addon-Fuel-Test").info("PASS {} amount={} ticks={} superheated={}",id,fuel.amount(),fuel.ticks(),fuel.superheated());
        }
        if(net.neoforged.fml.ModList.get().isLoaded("createaddition"))h.assertTrue(cca>0&&hot>0,"CCA ordinary/superheated fuel fixtures missing");
        if(net.neoforged.fml.ModList.get().isLoaded("createdieselgenerators"))h.assertTrue(diesel>0,"Diesel fuel fixtures missing");
        h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);h.succeed();
    }
}
