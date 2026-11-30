package dev.ccd.gametest;

import com.google.gson.GsonBuilder;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

/** Opt-in, isolated, sequential whole-world workloads. No wall-TPS claims: GameTest runs without sleeping. */
@GameTestHolder("ccd_perf") @PrefixGameTestTemplate(false)
public final class PerformanceSuiteTests {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("CCD-Performance");
    private static Session session;
    private static long tickStart, allocationStart, previousStart, startInterval;
    private static boolean sampled;
    public static boolean running() { return session != null; }
    private static final com.sun.management.ThreadMXBean ALLOCATIONS = allocationBean();
    private static com.sun.management.ThreadMXBean allocationBean() {
        if (!Boolean.getBoolean("ccd.perf.enabled")) return null;
        var bean = ManagementFactory.getThreadMXBean();
        if (bean instanceof com.sun.management.ThreadMXBean extended && extended.isThreadAllocatedMemorySupported()) {
            if (!extended.isThreadAllocatedMemoryEnabled()) extended.setThreadAllocatedMemoryEnabled(true);
            return extended;
        }
        return null;
    }
    private static long allocation() { return ALLOCATIONS == null ? -1 : ALLOCATIONS.getThreadAllocatedBytes(Thread.currentThread().threadId()); }
    @GameTest(template = "empty", timeoutTicks = 10_000_000)
    public static void sequentialPerformanceMatrix(GameTestHelper helper) throws Exception {
        if (!Boolean.getBoolean("ccd.perf.enabled")) { helper.succeed(); return; }
        helper.assertTrue(!dev.ccd.compat.pnp.PnPCompat.active(), "Base suite requires the native pipe engine");
        session = new Session(helper);
        NeoForge.EVENT_BUS.register(PerformanceSuiteTests.class);
        session.next();
    }
    @SubscribeEvent public static void pre(ServerTickEvent.Pre event) {
        long now = System.nanoTime();
        startInterval = previousStart == 0 ? 0 : now - previousStart;
        previousStart = now;
        sampled = session != null && session.measuring;
        if (sampled) { allocationStart = allocation(); tickStart = System.nanoTime(); }
    }
    @SubscribeEvent public static void post(ServerTickEvent.Post event) {
        var current = session;
        if (current == null) return;
        try {
            current.maintain();
            if (sampled) {
                current.samples.add(System.nanoTime() - tickStart);
                current.intervals.add(startInterval);
                long allocated = allocation();
                if (allocated >= 0 && allocationStart >= 0) current.allocated += allocated - allocationStart;
            }
            current.advance(sampled);
        } catch (Throwable error) {
            LOG.error("Performance workload failed: {}", current.current, error);
            current.close(); session = null;
            current.helper.fail("Performance workload failed: " + error);
        }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {
        if (session != null) { session.close(); session = null; }
    }
    private record Case(String group, String variant, int units, String mode, int repeat) {}
    private static final class Lane {
        BlockPos pos, sourcePos, targetPos;
        IFluidHandler source, target;
        KineticBlockEntity pump;
        FluidPackagerBlockEntity packager;
        long injected, removed, operations, measuredRemovedStart;
        final List<FluidStack> fluids = new ArrayList<>();
    }
    private static final class Session {
        final GameTestHelper helper;
        final ServerLevel level;
        final Path output;
        final List<Case> cases = new ArrayList<>();
        final List<BlockPos> placed = new ArrayList<>();
        final Set<Long> forced = new HashSet<>();
        final List<Lane> lanes = new ArrayList<>();
        final List<Long> samples = new ArrayList<>();
        final List<Long> intervals = new ArrayList<>();
        final List<Map<String, Object>> observations = new ArrayList<>();
        final List<Map<String, Object>> rows = new ArrayList<>();
        final int warmup = positive("warmup", 1200), ticks = positive("ticks", 6000);
        final long seed = Long.getLong("ccd.perf.seed", 20261130);
        int index = -1, elapsed;
        boolean measuring;
        long allocated, gcCount, gcMillis, heapStart, removedStart, opsStart, wallStart;
        UUID network;
        Case current;
        jdk.jfr.Recording recording;
        Session(GameTestHelper helper) throws Exception {
            this.helper = helper; level = helper.getLevel();
            output = Path.of(System.getProperty("ccd.perf.output")).toAbsolutePath();
            Files.createDirectories(output);
            var sizes = Arrays.stream(System.getProperty("ccd.perf.sizes", "16,64,256").split(",")).map(String::trim).map(Integer::parseInt).toList();
            helper.assertTrue(sizes.stream().allMatch(n -> n > 0 && n <= 256), "Sizes must be 1..256");
            var modes = List.of(System.getProperty("ccd.perf.modes", "idle,active,starved,blocked").split(","));
            helper.assertTrue(Set.of("idle", "active", "starved", "blocked").containsAll(modes), "Unknown workload mode");
            var groups = List.of(System.getProperty("ccd.perf.groups", "transport,storage,logistics").split(","));
            helper.assertTrue(Set.of("transport", "storage", "logistics").containsAll(groups), "Unknown workload group");
            String variantSelection = System.getProperty("ccd.perf.variants", "");
            var chosen = variantSelection.isBlank() ? Set.<String>of() : Set.of(variantSelection.split(","));
            helper.assertTrue(Set.of("native_pump", "booster_pump", "omni_pump", "native_single", "smart_single", "smart_four", "smart_cube_four", "direct", "bridge").containsAll(chosen), "Unknown workload variant");
            for (int repeat = 1; repeat <= positive("repeats", 3); repeat++) {
                var round = new ArrayList<Case>();
                for (String group : groups) {
                    var variants = switch (group) {
                        case "transport" -> List.of("native_pump", "booster_pump", "omni_pump");
                        case "storage" -> List.of("native_single", "smart_single", "smart_four", "smart_cube_four");
                        default -> List.of("direct", "bridge");
                    };
                    for (String variant : variants) if (chosen.isEmpty() || chosen.contains(variant)) for (int size : sizes) for (String mode : modes)
                        round.add(new Case(group, variant, size, mode, repeat));
                }
                Collections.shuffle(round, new Random(seed + repeat));
                cases.add(new Case("control", "empty", 0, "idle", repeat)); cases.addAll(round);
            }
            helper.assertTrue(cases.stream().anyMatch(c -> c.units > 0), "No workload selected");
            int max = sizes.stream().mapToInt(Integer::intValue).max().orElseThrow();
            var first = helper.absolutePos(new BlockPos(0, 0, 0));
            var last = helper.absolutePos(new BlockPos(16 * 8, 8, ((max - 1) / 16 + 1) * 4));
            for (int x = first.getX() >> 4; x <= last.getX() >> 4; x++) for (int z = first.getZ() >> 4; z <= last.getZ() >> 4; z++) {
                long chunk = ChunkPos.asLong(x, z);
                if (!level.getForcedChunks().contains(chunk)) { level.setChunkForced(x, z, true); forced.add(chunk); }
                level.getChunk(x, z);
            }
            var metadata = new LinkedHashMap<String, Object>();
            metadata.put("java", System.getProperty("java.runtime.version")); metadata.put("vm", System.getProperty("java.vm.name"));
            metadata.put("jvm_args", ManagementFactory.getRuntimeMXBean().getInputArguments());
            metadata.put("os", System.getProperty("os.name")); metadata.put("processors", Runtime.getRuntime().availableProcessors());
            metadata.put("max_heap_bytes", Runtime.getRuntime().maxMemory()); metadata.put("seed", seed);
            metadata.put("fixture_origin", first.toShortString());
            metadata.put("warmup_ticks", warmup); metadata.put("sample_ticks", ticks); metadata.put("cases", cases);
            metadata.put("realtime", Boolean.getBoolean("ccd.perf.realtime"));
            metadata.put("mods", ModList.get().getMods().stream().map(m -> m.getModId() + ":" + m.getVersion()).sorted().toList());
            metadata.put("timing", "ServerTickEvent.Pre to Post including fixture maintenance, excluding sleep, setup, export; see realtime flag and observed tick-start intervals; not a dedicated multiplayer server");
            metadata.put("network", "No clients; no packet/byte measurement. Logistics uses native links and request distribution, collects packages at machine output.");
            write("environment.json", metadata);
        }
        static int positive(String key, int fallback) {
            int value = Integer.getInteger("ccd.perf." + key, fallback);
            if (value < 1) throw new IllegalArgumentException("Positive value required: " + key);
            return value;
        }
        void set(BlockPos pos, BlockState state) { level.setBlock(pos, state, Block.UPDATE_ALL); placed.add(pos.immutable()); }
        IFluidHandler tank(BlockPos pos, boolean smart, int cube) {
            for (int x = 0; x < cube; x++) for (int y = 0; y < cube; y++) for (int z = 0; z < cube; z++)
                set(pos.offset(x, y, z), smart ? CopperDynamics.SMART_FLUID_TANK.get().defaultBlockState() : AllBlocks.FLUID_TANK.getDefaultState());
            return Objects.requireNonNull(level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null));
        }
        void motor(BlockPos pos, Direction facing, boolean running) {
            set(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, facing));
            ((CreativeMotorBlockEntity) level.getBlockEntity(pos)).generatedSpeed.setValue(running ? 64 : 0);
        }
        void buildLane(int number) {
            var lane = new Lane(); lanes.add(lane);
            var pos = helper.absolutePos(new BlockPos(4 + number % 16 * 8, 3, 2 + number / 16 * 4)); lane.pos = pos;
            lane.fluids.add(new FluidStack(Fluids.WATER, 1));
            switch (current.group) {
                case "transport" -> {
                    lane.sourcePos = pos.west(3); lane.targetPos = pos.east(3);
                    lane.source = tank(lane.sourcePos, false, 1); lane.target = tank(lane.targetPos, false, 1);
                    for (int offset : new int[]{-2, -1, 1, 2}) set(pos.offset(offset, 0, 0), AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X));
                    if (current.variant.equals("omni_pump")) {
                        set(pos, CopperDynamics.OMNI_PUMP.get().defaultBlockState().setValue(OmniPumpBlock.PORTS.get(Direction.WEST), OmniPumpBlock.INPUT)
                            .setValue(OmniPumpBlock.PORTS.get(Direction.EAST), OmniPumpBlock.OUTPUT).setValue(OmniPumpBlock.PORTS.get(Direction.UP), OmniPumpBlock.SHAFT));
                        motor(pos.above(), Direction.DOWN, !current.mode.equals("idle"));
                    } else if (current.variant.equals("booster_pump")) {
                        set(pos, CopperDynamics.BOOSTER_PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
                        motor(pos.above(), Direction.DOWN, !current.mode.equals("idle"));
                    } else {
                        set(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(PumpBlock.FACING, Direction.EAST));
                        set(pos.below(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
                        motor(pos.below().east(), Direction.WEST, !current.mode.equals("idle"));
                    }
                    lane.pump = (KineticBlockEntity) level.getBlockEntity(pos);
                }
                case "storage" -> {
                    boolean smart = !current.variant.equals("native_single");
                    int cube = current.variant.equals("smart_cube_four") ? 2 : 1;
                    lane.sourcePos = pos; lane.source = tank(pos, smart, cube);
                    if (current.variant.endsWith("four")) {
                        lane.fluids.add(new FluidStack(Fluids.LAVA, 1));
                        lane.fluids.add(new FluidStack(dev.ccd.CCDFluids.SLIME.get(), 1));
                        lane.fluids.add(new FluidStack(dev.ccd.CCDFluids.HAUNTING.get(), 1));
                    }
                }
                case "logistics" -> {
                    lane.sourcePos = pos.west(current.variant.equals("bridge") ? 2 : 1);
                    lane.source = tank(lane.sourcePos, true, 1);
                    if (current.variant.equals("bridge")) {
                        lane.targetPos = pos.west();
                        set(lane.targetPos, CopperDynamics.FLUID_BRIDGE.get().defaultBlockState().setValue(FluidAccessBlock.FACING, Direction.WEST));
                    }
                    set(pos, CopperDynamics.FLUID_PACKAGER.get().defaultBlockState().setValue(PackagerBlock.FACING, Direction.EAST));
                    lane.packager = (FluidPackagerBlockEntity) level.getBlockEntity(pos);
                    set(pos.above(), AllBlocks.STOCK_LINK.getDefaultState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
                    var link = (PackagerLinkBlockEntity) level.getBlockEntity(pos.above()); link.behaviour.freqId = network;
                    helper.assertTrue(link.getPackager() == lane.packager, "Link did not target benchmark packager");
                    if (current.mode.equals("blocked")) lane.packager.heldBox = FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER, 4000));
                }
                default -> throw new IllegalStateException(current.group);
            }
        }
        void next() throws Exception {
            cleanup();
            if (++index == cases.size()) { write("results.json", rows); close(); session = null; helper.succeed(); return; }
            current = cases.get(index); elapsed = 0; measuring = false; samples.clear(); intervals.clear(); observations.clear(); allocated = 0;
            level.random.setSeed(seed); network = UUID.nameUUIDFromBytes(current.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            for (int i = 0; i < current.units; i++) buildLane(i);
            LOG.info("CASE {}/{} {}", index + 1, cases.size(), current);
        }
        void maintain() {
            if (elapsed % 10 != 0) return;
            for (var lane : lanes) {
                // Keep a real resident sample of every fluid while active IO runs.
                if (elapsed == 0 && current.group.equals("storage") && current.mode.equals("active"))
                    for (var fluid : lane.fluids) lane.injected += lane.source.fill(fluid.copyWithAmount(1000), FluidAction.EXECUTE);
                if (!current.mode.equals("starved") && (!current.mode.equals("idle") || elapsed == 0)) {
                    int capacity = lane.source instanceof SmartTankClusterInventory smart ? smart.capacity() : lane.source.getTankCapacity(0);
                    for (var fluid : lane.fluids) {
                        int offer = current.mode.equals("blocked") ? Integer.MAX_VALUE : 1000;
                        if (current.group.equals("storage") && current.mode.equals("blocked")) {
                            long stored = 0;
                            for (int i = 0; i < lane.source.getTanks(); i++) {
                                var sample = lane.source.getFluidInTank(i);
                                if (FluidStack.isSameFluidSameComponents(fluid, sample)) stored += sample.getAmount();
                            }
                            offer = (int)Math.max(0, capacity / lane.fluids.size() - stored);
                        }
                        lane.injected += lane.source.fill(fluid.copyWithAmount(offer), FluidAction.EXECUTE);
                    }
                }
                if (current.group.equals("storage")) {
                    if (current.mode.equals("active") || current.mode.equals("starved")) for (var fluid : lane.fluids) {
                        lane.removed += lane.source.drain(fluid.copyWithAmount(1000), FluidAction.EXECUTE).getAmount(); lane.operations++;
                    }
                    // Exercise the live capability read path (including the shared snapshot).
                    for (int i = 0; i < lane.source.getTanks(); i++) { lane.source.getFluidInTank(i); lane.source.getTankCapacity(i); }
                } else if (current.group.equals("transport")) {
                    if (current.mode.equals("blocked")) lane.injected += lane.target.fill(new FluidStack(Fluids.WATER, Integer.MAX_VALUE), FluidAction.EXECUTE);
                    else lane.removed += lane.target.drain(Integer.MAX_VALUE, FluidAction.EXECUTE).getAmount();
                } else if (!current.mode.equals("blocked")) {
                    var output = level.getCapability(Capabilities.ItemHandler.BLOCK, lane.pos, Direction.EAST);
                    if (output != null) lane.removed += FluidPackageItem.contents(output.extractItem(0, 1, false)).getAmount();
                }
            }
            if (current.group.equals("logistics")) {
                var token = FluidStockItem.of(new FluidStack(Fluids.WATER, 1));
                int stock = LogisticsManager.getStockOf(network, token, null);
                long physical = lanes.stream().mapToLong(l -> amount(l.source)).sum();
                helper.assertTrue(stock == physical, "Network stock disagrees with physical fluid: " + stock + "/" + physical);
                if (!current.mode.equals("idle") && elapsed % 40 == 0) {
                    int demand = current.units * 1000;
                    LogisticsManager.broadcastPackageRequest(network, com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType.RESTOCK,
                        PackageOrderWithCrafts.simple(List.of(new BigItemStack(token, demand))), null, "benchmark");
                    for (var lane : lanes) lane.operations++;
                }
            }
        }
        void advance(boolean sampledTick) throws Exception {
            elapsed++;
            if (!measuring && elapsed >= warmup) {
                for (var lane : lanes) if (lane.pump != null && !current.mode.equals("idle"))
                    helper.assertTrue(lane.pump.getSpeed() != 0 && !lane.pump.isOverStressed(), "Pump not genuinely powered");
                if (current.group.equals("storage") && !current.mode.equals("starved")) for (var lane : lanes) {
                    int kinds = 0;
                    for (int i = 0; i < lane.source.getTanks(); i++) if (!lane.source.getFluidInTank(i).isEmpty()) kinds++;
                    helper.assertTrue(kinds == lane.fluids.size(), "Storage workload does not contain its configured fluid kinds");
                }
                measuring = true; removedStart = removed(); opsStart = operations(); gcCount = gc(false); gcMillis = gc(true);
                for (var lane : lanes) lane.measuredRemovedStart = lane.removed;
                if (Boolean.getBoolean("ccd.perf.jfr")) {
                    recording = new jdk.jfr.Recording(jdk.jfr.Configuration.getConfiguration("profile"));
                    recording.setToDisk(true); recording.start();
                }
                heapStart = heap(); wallStart = System.nanoTime();
            } else if (sampledTick && samples.size() == ticks) {
                finishRecording();
                validateBalances();
                for (var lane : lanes) {
                    if (current.mode.equals("active") && lane.packager == null)
                        helper.assertTrue(lane.removed > lane.measuredRemovedStart, "An active lane produced no throughput: " + current + " " + lane.pos);
                }
                long throughput = removed() - removedStart;
                if (current.mode.equals("active")) helper.assertTrue(throughput > 0, "Active scenario produced no throughput: " + current);
                else helper.assertTrue(throughput == 0, "Inactive scenario transferred fluid: " + current);
                var sorted = samples.stream().mapToLong(Long::longValue).sorted().toArray();
                var row = new LinkedHashMap<String, Object>();
                row.put("group", current.group); row.put("variant", current.variant); row.put("mode", current.mode); row.put("units", current.units); row.put("repeat", current.repeat);
                row.put("ticks", samples.size()); row.put("mean_ms", samples.stream().mapToLong(Long::longValue).average().orElseThrow() / 1e6);
                row.put("p95_ms", percentile(sorted, .95)); row.put("p99_ms", percentile(sorted, .99)); row.put("max_ms", sorted[sorted.length - 1] / 1e6);
                row.put("allocated_bytes", ALLOCATIONS == null ? null : allocated); row.put("gc_count", gc(false) - gcCount); row.put("gc_ms", gc(true) - gcMillis);
                row.put("heap_start_bytes", heapStart); row.put("heap_end_bytes", heap()); row.put("delivered_mb", throughput); row.put("operations", operations() - opsStart);
                row.put("wall_seconds", (System.nanoTime() - wallStart) / 1e9); row.put("conservation", true);
                row.put("pending_packages", lanes.stream().filter(l -> l.packager != null).mapToInt(l -> l.packager.queuedExitingPackages.size() + (l.packager.heldBox.isEmpty() ? 0 : 1)).sum());
                var positiveIntervals = intervals.stream().mapToLong(Long::longValue).filter(n -> n > 0).sorted().toArray();
                double meanInterval = Arrays.stream(positiveIntervals).average().orElseThrow();
                row.put("observed_tick_hz", 1e9 / meanInterval);
                row.put("mean_start_interval_ms", meanInterval / 1e6);
                row.put("p99_start_interval_ms", percentile(positiveIntervals, .99));
                row.put("max_start_interval_ms", positiveIntervals[positiveIntervals.length - 1] / 1e6);
                row.put("observations", List.copyOf(observations));
                rows.add(row); write("results.json", rows);
                var csv = new StringBuilder("tick,server_window_ns,server_start_interval_ns\n");
                for (int i = 0; i < samples.size(); i++) csv.append(i).append(',').append(samples.get(i)).append(',').append(intervals.get(i)).append('\n');
                Files.writeString(output.resolve(String.format(Locale.ROOT, "%03d-%s-%s-%d-%s-r%d.csv", index, current.group, current.variant, current.units, current.mode, current.repeat)), csv);
                LOG.info("RESULT {}", row); next();
            } else if (sampledTick && Boolean.getBoolean("ccd.perf.realtime") && samples.size() % 600 == 0) {
                validateBalances();
                var observation = new LinkedHashMap<String, Object>();
                observation.put("ticks", samples.size()); observation.put("wall_seconds", (System.nanoTime() - wallStart) / 1e9);
                observation.put("heap_bytes", heap()); observation.put("gc_count", gc(false) - gcCount); observation.put("gc_ms", gc(true) - gcMillis);
                long[] recent = samples.subList(Math.max(0, samples.size() - 600), samples.size()).stream().mapToLong(Long::longValue).sorted().toArray();
                observation.put("recent_p99_ms", percentile(recent, .99));
                observation.put("recent_mean_ms", Arrays.stream(recent).average().orElseThrow() / 1e6);
                observation.put("delivered_mb", removed() - removedStart);
                observation.put("pending_packages", lanes.stream().filter(l -> l.packager != null).mapToInt(l -> l.packager.queuedExitingPackages.size() + (l.packager.heldBox.isEmpty() ? 0 : 1)).sum());
                observation.put("conservation", true); observations.add(observation);
                write("progress.json", Map.of("case", current, "observations", observations));
                LOG.info("PROGRESS {} ticks={}/{} wall_s={} pending={} conservation=ok", current, samples.size(), ticks, observation.get("wall_seconds"), observation.get("pending_packages"));
            }
        }
        void validateBalances() {
            for (var lane : lanes) {
                long retained = amount(lane.source) + (lane.target == null ? 0 : amount(lane.target));
                if (lane.packager != null) {
                    retained += FluidPackageItem.contents(lane.packager.heldBox).getAmount();
                    for (var queued : lane.packager.queuedExitingPackages) retained += (long) FluidPackageItem.contents(queued.stack).getAmount() * queued.count;
                    retained += lane.packager.getRecovery().getAmount();
                }
                long fixtureCargo = lane.packager != null && current.mode.equals("blocked") ? 4000 : 0;
                helper.assertTrue(lane.injected + fixtureCargo == lane.removed + retained, "Fluid conservation failed: " + current + " " + lane.injected + "/" + lane.removed + "/" + retained);
            }
        }
        static double percentile(long[] sorted, double fraction) { return sorted[Math.max(0, (int)Math.ceil(sorted.length * fraction) - 1)] / 1e6; }
        static long amount(IFluidHandler handler) { long total = 0; for (int i = 0; i < handler.getTanks(); i++) total += handler.getFluidInTank(i).getAmount(); return total; }
        long removed() { return lanes.stream().mapToLong(l -> l.removed).sum(); }
        long operations() { return lanes.stream().mapToLong(l -> l.operations).sum(); }
        static long heap() { return ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed(); }
        static long gc(boolean time) { return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b -> Math.max(0, time ? b.getCollectionTime() : b.getCollectionCount())).sum(); }
        void write(String name, Object value) throws java.io.IOException {
            Files.writeString(output.resolve(name), new GsonBuilder().setPrettyPrinting().create().toJson(value));
        }
        void cleanup() {
            // Remove BEs first: fixture cleanup must not materialize package drops or split a captured tank twice.
            for (var pos : placed) if (level.getBlockEntity(pos) instanceof PackagerLinkBlockEntity link) link.behaviour.destroy();
            for (var pos : placed) level.removeBlockEntity(pos);
            for (var pos : placed) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            placed.clear(); lanes.clear();
            if (network != null) { LogisticsManager.SUMMARIES.invalidate(network); LogisticsManager.ACCURATE_SUMMARIES.invalidate(network); }
        }
        void close() {
            NeoForge.EVENT_BUS.unregister(PerformanceSuiteTests.class);
            cleanup();
            for (long chunk : forced) level.setChunkForced(ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false);
            forced.clear();
            try { finishRecording(); } catch (Exception error) { LOG.error("JFR export failed", error); }
        }
        void finishRecording() throws java.io.IOException {
            if (recording == null) return;
            try {
                recording.stop();
                recording.dump(output.resolve(String.format(Locale.ROOT, "%03d-%s-%s-%d-%s-r%d.jfr", index,
                    current.group, current.variant, current.units, current.mode, current.repeat)));
            } finally { recording.close(); recording = null; }
        }
    }
}
