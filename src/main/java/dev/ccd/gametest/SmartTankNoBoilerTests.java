package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.SmartFluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class SmartTankNoBoilerTests {
    @GameTest(template="empty")
    public static void smartTanksCannotRetainBoilerState(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,CopperDynamics.SMART_FLUID_TANK.get());
        h.setBlock(pos.east(3),CopperDynamics.HORIZONTAL_SMART_TANK.get());
        h.runAfterDelay(5,()->{
        for(var at:java.util.List.of(pos,pos.east(3))){
            var tank=(SmartFluidTankBlockEntity)h.getBlockEntity(at);
            tank.inventory.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
            long before=tank.inventory.amount();
            h.assertTrue(before==1000,"Fixture could not store water");
            tank.boiler.attachedEngines=1;tank.boiler.activeHeat=10;
            tank.updateBoilerState();
            h.assertTrue(!tank.boiler.isActive(),"Smart tank formed a boiler");
            tank.boiler.attachedEngines=1;tank.boiler.activeHeat=10;
            tank.updateBoilerTemperature();
            h.assertTrue(!tank.boiler.isActive(),"Temperature update retained a boiler");
            tank.boiler.attachedEngines=1;tank.boiler.activeHeat=10;
            tank.tick();
            h.assertTrue(!tank.boiler.isActive(),"Tick retained stale boiler state");
            h.assertTrue(tank.inventory.amount()==1000,"Disabling boiler changed stored water");
        }
        h.succeed();
        });
    }
}
