package dev.ccd.gametest;

import java.util.Map;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packagerLink.RequestPromise;
import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;
import dev.ccd.content.FluidStockItem;
import dev.ccd.logistics.FluidArrivalTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class DeepAuditRegressionTests {
    private static FluidArrivalTracker.Kind kind(FluidStack fluid) {
        return new FluidArrivalTracker.Kind(fluid.getFluid(), fluid.getComponentsPatch());
    }
    private static FluidArrivalTracker.View water(int amount) {
        return new FluidArrivalTracker.View(Map.of(kind(new FluidStack(Fluids.WATER, 1)), amount), fluid -> true);
    }
    @GameTest(template="empty")
    public static void overlappingEntranceArrivalsAndRefillsSettleOnce(GameTestHelper h) {
        var a = new FluidArrivalTracker.Source(h.getLevel().dimension(), new BlockPos(1, 2, 1));
        var b = new FluidArrivalTracker.Source(h.getLevel().dimension(), new BlockPos(3, 2, 1));
        var token = FluidStockItem.of(new FluidStack(Fluids.WATER, 1));
        var queue = new RequestPromiseQueue(() -> {});
        queue.add(new RequestPromise(new BigItemStack(token, 8000)));
        var emptyBridge = Map.of(a, water(0), b, water(0));
        FluidArrivalTracker.observe(queue, Map.of(), emptyBridge);
        var filledBridge = Map.of(a, water(1000), b, water(2000));
        FluidArrivalTracker.observe(queue, emptyBridge, filledBridge);
        FluidArrivalTracker.observe(queue, Map.of(a, water(0)), Map.of(a, water(1000)));
        h.assertTrue(queue.getTotalPromisedAndRemoveExpired(token, 10000) == 5000, "Overlapping bridge and direct entrance settled an arrival twice");
        var drainedBridge = Map.of(a, water(0), b, water(2000));
        FluidArrivalTracker.observe(queue, filledBridge, drainedBridge);
        FluidArrivalTracker.observe(queue, Map.of(a, water(0)), Map.of(a, water(1000)));
        FluidArrivalTracker.observe(queue, drainedBridge, filledBridge);
        h.assertTrue(queue.getTotalPromisedAndRemoveExpired(token, 10000) == 4000, "Refill was missed or settled through both entrances");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void filteredViewsNeverReannounceExistingStock(GameTestHelper h) {
        var source = new FluidArrivalTracker.Source(h.getLevel().dimension(), new BlockPos(1, 2, 1));
        var water = kind(new FluidStack(Fluids.WATER, 1));
        var lava = kind(new FluidStack(Fluids.LAVA, 1));
        var amounts = Map.of(water, 1000, lava, 1000);
        var waterView = new FluidArrivalTracker.View(amounts, fluid -> fluid.getFluid() == Fluids.WATER);
        var lavaView = new FluidArrivalTracker.View(amounts, fluid -> fluid.getFluid() == Fluids.LAVA);
        var queue = new RequestPromiseQueue(() -> {});
        var waterToken = FluidStockItem.of(water.sample());
        var lavaToken = FluidStockItem.of(lava.sample());
        queue.add(new RequestPromise(new BigItemStack(waterToken, 4000)));
        queue.add(new RequestPromise(new BigItemStack(lavaToken, 4000)));
        FluidArrivalTracker.observe(queue, Map.of(), Map.of(source, waterView));
        FluidArrivalTracker.observe(queue, Map.of(), Map.of(source, lavaView));
        for (int i = 0; i < 3; i++) {
            FluidArrivalTracker.observe(queue, Map.of(source, waterView), Map.of(source, waterView));
            FluidArrivalTracker.observe(queue, Map.of(source, lavaView), Map.of(source, lavaView));
        }
        h.assertTrue(queue.getTotalPromisedAndRemoveExpired(waterToken, 10000) == 4000
            && queue.getTotalPromisedAndRemoveExpired(lavaToken, 10000) == 4000, "Alternating filtered entrances fabricated arrivals");
        var refill = Map.of(water, 1500, lava, 1000);
        FluidArrivalTracker.observe(queue, Map.of(source, waterView), Map.of(source,
            new FluidArrivalTracker.View(refill, waterView.visible())));
        FluidArrivalTracker.observe(queue, Map.of(source, lavaView), Map.of(source,
            new FluidArrivalTracker.View(refill, lavaView.visible())));
        h.assertTrue(queue.getTotalPromisedAndRemoveExpired(waterToken, 10000) == 3500
            && queue.getTotalPromisedAndRemoveExpired(lavaToken, 10000) == 4000, "Filtered refill changed the wrong promise");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void physicalArrivalSnapshotsSurviveReloadAndKeepComponents(GameTestHelper h) {
        var source = new FluidArrivalTracker.Source(h.getLevel().dimension(), new BlockPos(1, 2, 1));
        var ordinary = new FluidStack(Fluids.WATER, 1);
        var named = ordinary.copy();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Separate sample"));
        var plainKind = kind(ordinary);
        var namedKind = kind(named);
        var previous = Map.of(source, new FluidArrivalTracker.View(Map.of(plainKind, 1000, namedKind, 1000), fluid -> true));
        var restored = FluidArrivalTracker.load(FluidArrivalTracker.save(previous, h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(restored.get(source).amounts().equals(previous.get(source).amounts()), "Reload merged fluid components or lost physical source identity");
        var queue = new RequestPromiseQueue(() -> {});
        var plainToken = FluidStockItem.of(ordinary);
        var namedToken = FluidStockItem.of(named);
        queue.add(new RequestPromise(new BigItemStack(plainToken, 4000)));
        queue.add(new RequestPromise(new BigItemStack(namedToken, 4000)));
        FluidArrivalTracker.observe(queue, restored, Map.of(source,
            new FluidArrivalTracker.View(Map.of(plainKind, 1000, namedKind, 1250), fluid -> true)));
        h.assertTrue(queue.getTotalPromisedAndRemoveExpired(plainToken, 10000) == 4000
            && queue.getTotalPromisedAndRemoveExpired(namedToken, 10000) == 3750, "Reload lost the arrival baseline or merged distinct components");
        var current=Map.of(source,new FluidArrivalTracker.View(Map.of(plainKind,1000,namedKind,1250),fluid -> true));
        var savedQueue=queue.write(h.getLevel().registryAccess());
        h.assertTrue(savedQueue.contains("CCDPhysicalStock"),"Native promise queue did not save its physical arrival baseline");
        var reloaded=RequestPromiseQueue.read(savedQueue,h.getLevel().registryAccess(),() -> {});
        // A second entrance may still have an older local stock snapshot when it loads.
        FluidArrivalTracker.observe(reloaded,previous,current);
        h.assertTrue(reloaded.getTotalPromisedAndRemoveExpired(namedToken,10000)==3750,
            "An entrance with an older snapshot settled the same arrival again after reload");
        FluidArrivalTracker.observe(reloaded,current,Map.of(source,
            new FluidArrivalTracker.View(Map.of(plainKind,1000,namedKind,0),fluid -> true)));
        reloaded=RequestPromiseQueue.read(reloaded.write(h.getLevel().registryAccess()),h.getLevel().registryAccess(),() -> {});
        FluidArrivalTracker.observe(reloaded,current,current);
        h.assertTrue(reloaded.getTotalPromisedAndRemoveExpired(namedToken,10000)==2500,
            "Reload discarded a zero baseline and missed the refill through an older entrance");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void horizontalTankLightFollowsHeightOnBothAxes(GameTestHelper h) {
        for (var axis : new net.minecraft.core.Direction.Axis[]{net.minecraft.core.Direction.Axis.X, net.minecraft.core.Direction.Axis.Z}) {
            var origin = new BlockPos(axis == net.minecraft.core.Direction.Axis.X ? 1 : 5, 2, 1);
            var members = new java.util.ArrayList<dev.ccd.content.HorizontalSmartTankBlockEntity>();
            for (int along = 0; along < 2; along++) for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
                var offset = axis == net.minecraft.core.Direction.Axis.X ? new BlockPos(along, x, z) : new BlockPos(x, z, along);
                var pos = origin.offset(offset);
                h.setBlock(pos, dev.ccd.CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState()
                    .setValue(dev.ccd.content.HorizontalSmartTankBlock.AXIS, axis));
                var part = (dev.ccd.content.HorizontalSmartTankBlockEntity) h.getBlockEntity(pos);
                part.preventConnectivityUpdate();
                part.setController(h.absolutePos(origin));
                members.add(part);
            }
            var root = members.getFirst();
            root.setWidth(2);
            root.setHeight(2);
            var lava = new FluidStack(Fluids.LAVA, 1000);
            root.inventory.fill(lava, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            root.tick();
            int bright = (int) (lava.getFluidType().getLightLevel(lava) / 1.2f);
            for (var member : members) {
                int expected = member.getBlockPos().getY() == root.getBlockPos().getY() ? bright : 1;
                int actual = member.saveWithFullMetadata(h.getLevel().registryAccess()).getInt("Luminosity");
                h.assertTrue(actual == expected, "Horizontal tank illumination followed width rather than height on " + axis);
            }
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void miningOneFluidPanelNeverReturnsAnItemGauge(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos.below(),net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(pos,dev.ccd.CopperDynamics.FLUID_GAUGE.get().defaultBlockState().setValue(
            com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.FACE,net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        var gauge=(dev.ccd.content.FluidGaugeBlockEntity)h.getBlockEntity(pos);
        for(var slot:com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot.values())
            gauge.addPanel(slot,java.util.UUID.randomUUID());
        var block=dev.ccd.CopperDynamics.FLUID_GAUGE.get();
        boolean removed=block.onDestroyedByPlayer(gauge.getBlockState(),h.getLevel(),gauge.getBlockPos(),
            h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL),true,net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState());
        h.assertTrue(!removed&&gauge.activePanels()==3,"Breaking a subpanel removed the entire gauge");
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(gauge.getBlockPos()).inflate(1));
        h.assertTrue(drops.size()==1&&drops.getFirst().getItem().is(dev.ccd.CopperDynamics.FLUID_GAUGE_ITEM.get()),
            "Mining a fluid subpanel returned an ordinary item factory gauge");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void ctrlCopiedFluidGaugeCanAddAnotherPanel(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos.below(),net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(pos,dev.ccd.CopperDynamics.FLUID_GAUGE.get().defaultBlockState().setValue(
            com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.FACE,net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        var gauge=(dev.ccd.content.FluidGaugeBlockEntity)h.getBlockEntity(pos);
        var copied=new net.minecraft.world.item.ItemStack(dev.ccd.CopperDynamics.FLUID_GAUGE_ITEM.get(),2);
        var network=java.util.UUID.randomUUID();
        var data=new net.minecraft.nbt.CompoundTag();
        var panel=new net.minecraft.nbt.CompoundTag();panel.putUUID("Freq",network);data.put("top_left",panel);
        net.minecraft.world.level.block.entity.BlockEntity.addEntityType(data,dev.ccd.CopperDynamics.FLUID_GAUGE_BE.get());
        copied.set(DataComponents.BLOCK_ENTITY_DATA,net.minecraft.world.item.component.CustomData.of(data));
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,copied);
        var absolute=h.absolutePos(pos);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absolute),
            net.minecraft.core.Direction.UP,absolute,false);
        var target=dev.ccd.content.FluidGaugeBlock.getTargetedSlot(absolute,gauge.getBlockState(),hit.getLocation());
        gauge.getBlockState().useItemOn(copied,h.getLevel(),player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
        h.assertTrue(gauge.activePanels()==1&&gauge.panels.get(target).network.equals(network)&&copied.getCount()==1,
            "Ctrl-copied panel data was not normalized through Create's native frequency helper");
        h.succeed();
    }
}
