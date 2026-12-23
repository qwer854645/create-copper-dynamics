package dev.ccd.gametest;

import dev.ccd.content.SmartTankInventory;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Isolated regression namespace shared by both sides of performance comparisons. */
@GameTestHolder("ccd_opt")
@PrefixGameTestTemplate(false)
public final class OptimizationRegressionTests {
    @GameTest(template="empty")
    public static void componentKindsAndDuplicateSlots(GameTestHelper h) {
        var tank = new SmartTankInventory(() -> 4000, () -> 8, () -> {});
        var named = new FluidStack(Fluids.WATER, 500);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("distinct water"));
        tank.restoreMounted(List.of(new FluidStack(Fluids.WATER, 300), FluidStack.EMPTY,
            new FluidStack(Fluids.WATER, 400), named, new FluidStack(Fluids.LAVA, 200)));
        h.assertTrue(tank.amount()==1400 && tank.kinds()==3,"Totals or component-aware kinds changed");
        var request = named.copyWithAmount(600);
        h.assertTrue(tank.drain(request,FluidAction.SIMULATE).getAmount()==500 && tank.amount()==1400,"Simulation changed inventory or mixed components");
        h.assertTrue(tank.drain(request,FluidAction.EXECUTE).getAmount()==500 && tank.kinds()==2 && tank.amount()==900,"Component-specific drain changed");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void perSlotNotificationsAndSimulation(GameTestHelper h) {
        var events = new ArrayList<Long>();
        var holder = new SmartTankInventory[1];
        holder[0] = new SmartTankInventory(() -> 4000, () -> 8, () -> events.add(holder[0].amount()));
        var tank = holder[0];
        tank.restoreMounted(List.of(new FluidStack(Fluids.WATER,300),new FluidStack(Fluids.WATER,400),new FluidStack(Fluids.LAVA,200)));
        events.clear();
        var request = new FluidStack(Fluids.WATER,600);
        h.assertTrue(tank.drain(request,FluidAction.SIMULATE).getAmount()==600 && events.isEmpty() && tank.amount()==900,"Simulated drain mutated inventory or notified");
        var result = tank.drain(request,FluidAction.EXECUTE);
        h.assertTrue(result.getAmount()==600 && request.getAmount()==600 && events.equals(List.of(600L,300L)),"Per-slot notification sequence or requested amount changed");
        result.setAmount(1);
        h.assertTrue(tank.amount()==300 && tank.kinds()==2,"Returned fluid aliases real storage");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void untargetedDrainCapturesBeforeCallback(GameTestHelper h) {
        var armed = new boolean[1];
        var holder = new SmartTankInventory[1];
        holder[0] = new SmartTankInventory(() -> 4000, () -> 8, () -> {
            if (armed[0]) {
                armed[0]=false;
                holder[0].restoreMounted(List.of(new FluidStack(Fluids.LAVA,800)));
            }
        });
        holder[0].restoreMounted(List.of(new FluidStack(Fluids.WATER,500)));
        armed[0]=true;
        var result=holder[0].drain(200,FluidAction.EXECUTE);
        h.assertTrue(result.getFluid()==Fluids.WATER && result.getAmount()==200 && holder[0].getFluidInTank(0).getFluid()==Fluids.LAVA && holder[0].amount()==800,"Callback changed returned identity or ordering");
        h.succeed();
    }
    @GameTest(template="empty") public static void filterAndIndependentSources(GameTestHelper h) { FluidAccessTests.bridgeFiltersAndIndependentSources(h); }
    @GameTest(template="empty") public static void redstoneReconnection(GameTestHelper h) { FluidAccessTests.powerDisconnectsExistingHandlerAndReconnects(h); }
    @GameTest(template="empty") public static void stalePortAndSimulation(GameTestHelper h) { FluidAccessTests.portsCannotExtendPorts(h); }
    @GameTest(template="empty") public static void loopProtection(GameTestHelper h) { FluidAccessTests.loopsAreUnavailable(h); }
    @GameTest(template="empty") public static void overlappingStock(GameTestHelper h) { FluidAccessTests.overlappingStockCountsOnce(h); }
    @GameTest(template="empty") public static void excludedSharedInventory(GameTestHelper h) { FluidAccessTests.vaultShellsShareOneLogisticsInventoryIdentity(h); }
    @GameTest(template="empty") public static void reservedFluidWithoutContainer(GameTestHelper h) { FluidAccessTests.explicitFilterReservesFluidEvenWhenItsContainerIsMissing(h); }
    @GameTest(template="empty") public static void bridgeCannotExtendPort(GameTestHelper h) { FluidAccessTests.bridgeFillsDirectContainerWhenPortSourceRejects(h); }
    @GameTest(template="empty") public static void bridgeCannotBeExtended(GameTestHelper h) { FluidAccessTests.bridgeCannotBeExtendedByPort(h); }
    @GameTest(template="empty", timeoutTicks=200) public static void tankFormationAndSplit(GameTestHelper h) { ClientFeedbackTests.horizontalTankJoinsAndSplits(h); }
    @GameTest(template="empty") public static void filterOwnershipOnRotation(GameTestHelper h) { FluidBridgeTransformTests.wrenchTransfersRealFilterWithoutRefundingAnExtraItem(h); }
}
