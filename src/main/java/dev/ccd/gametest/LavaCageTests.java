package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.WireMeshLavaCageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class LavaCageTests {
    @GameTest(template="empty") public static void lavaCageKeepsFixedSourceAcrossDrainDisposalAndReload(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.WIRE_MESH_LAVA_CAGE.get());
        var be=(WireMeshLavaCageBlockEntity)h.getBlockEntity(pos);
        for(var side:Direction.values()) {
            var tank=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),side);
            h.assertTrue(tank!=null,"Missing sided interface");
            for(int i=0;i<3;i++) {
                var drained=tank.drain(1000000,FluidAction.EXECUTE);
                h.assertTrue(drained.getFluid()==Fluids.LAVA&&drained.getAmount()==1000000,"Source exhausted");
            }
            tank.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
            h.assertTrue(tank.getFluidInTank(0).getFluid()==Fluids.LAVA,"Disposal changed source");
        }
        var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());
        h.assertTrue(be.getTankInventory().getFluid().getFluid()==Fluids.LAVA,"Reload changed source");
        h.assertTrue(be.openFluidHandler()==be.getTankInventory(),"Open port differs from source");h.succeed();
    }
}
