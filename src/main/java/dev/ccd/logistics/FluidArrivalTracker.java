package dev.ccd.logistics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;
import dev.ccd.content.FluidStockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/** Arrival ownership follows physical storage, including overlapping filtered entrances. */
public final class FluidArrivalTracker {
    private FluidArrivalTracker() {}
    public record Source(ResourceKey<Level> dimension, BlockPos position) {
        public Source { position = position.immutable(); }
    }
    public record Kind(Fluid fluid, DataComponentPatch components) {
        public FluidStack sample() { return new FluidStack(fluid.builtInRegistryHolder(), 1, components); }
    }
    public record View(Map<Kind, Integer> amounts, Predicate<FluidStack> visible) {
        public View { amounts = Map.copyOf(amounts); }
    }
    private record Arrival(Kind kind, int amount) {}
    public interface QueueState { void ccd$arrivalsChanged(); }
    private static final Map<RequestPromiseQueue, Map<Source, Map<Kind, Integer>>> QUEUES = new WeakHashMap<>();

    public static Map<Source, View> snapshot(Level level, List<FluidAccess.Source> sources) {
        var result = new HashMap<Source, View>();
        for (var source : sources) {
            var amounts = new HashMap<Kind, Integer>();
            for (int slot = 0; slot < source.handler().getTanks(); slot++) {
                var fluid = source.handler().getFluidInTank(slot);
                if (fluid.isEmpty()) continue;
                var kind = new Kind(fluid.getFluid(), fluid.getComponentsPatch());
                amounts.merge(kind, fluid.getAmount(), (a, b) -> (int) Math.min(BigItemStack.INF, (long) a + b));
            }
            result.put(new Source(level.dimension(), source.identity()), new View(amounts, source.filter()));
        }
        return Map.copyOf(result);
    }

    public static ListTag save(Map<Source, View> snapshot, HolderLookup.Provider registries) {
        var result = new ListTag();
        snapshot.forEach((source, view) -> {
            var entry = new CompoundTag();
            entry.putString("Dimension", source.dimension.location().toString());
            entry.putLong("Position", source.position.asLong());
            var fluids = new ListTag();
            view.amounts.forEach((kind, amount) -> {
                var fluid = new CompoundTag();
                fluid.put("Fluid", kind.sample().saveOptional(registries));
                fluid.putInt("Amount", amount);
                fluids.add(fluid);
            });
            entry.put("Fluids", fluids);
            result.add(entry);
        });
        return result;
    }

    public static Map<Source, View> load(ListTag snapshot, HolderLookup.Provider registries) {
        var result = new HashMap<Source, View>();
        for (int index = 0; index < snapshot.size(); index++) {
            var entry = snapshot.getCompound(index);
            var dimension = ResourceLocation.tryParse(entry.getString("Dimension"));
            if (dimension == null) continue;
            var amounts = new HashMap<Kind, Integer>();
            var fluids = entry.getList("Fluids", Tag.TAG_COMPOUND);
            for (int slot = 0; slot < fluids.size(); slot++) {
                var saved = fluids.getCompound(slot);
                var fluid = FluidStack.parseOptional(registries, saved.getCompound("Fluid"));
                if (!fluid.isEmpty()) amounts.put(new Kind(fluid.getFluid(), fluid.getComponentsPatch()),
                    Math.clamp(saved.getInt("Amount"), 0, BigItemStack.INF));
            }
            result.put(new Source(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(entry.getLong("Position"))),
                new View(amounts, fluid -> true));
        }
        return Map.copyOf(result);
    }

    public static ListTag saveQueue(RequestPromiseQueue queue, HolderLookup.Provider registries) {
        var known = QUEUES.get(queue);
        if (known == null) return new ListTag();
        var views = new HashMap<Source, View>();
        known.forEach((source, amounts) -> views.put(source, new View(amounts, fluid -> true)));
        return save(views, registries);
    }

    public static void loadQueue(RequestPromiseQueue queue, ListTag saved, HolderLookup.Provider registries) {
        var known = new HashMap<Source, Map<Kind, Integer>>();
        load(saved, registries).forEach((source, view) -> known.put(source, new HashMap<>(view.amounts)));
        QUEUES.put(queue, known);
    }

    public static void observe(RequestPromiseQueue queue, Map<Source, View> previous, Map<Source, View> current) {
        var known = QUEUES.computeIfAbsent(queue, ignored -> new HashMap<>());
        var arrivals = new ArrayList<Arrival>();
        boolean[] changed = {false};
        current.forEach((source, view) -> {
            var stored = known.computeIfAbsent(source, ignored -> new HashMap<>());
            var before = previous.get(source);
            var kinds = new java.util.HashSet<>(stored.keySet());
            kinds.addAll(view.amounts.keySet());
            if (before != null) kinds.addAll(before.amounts.keySet());
            for (var kind : kinds) {
                if (!view.visible.test(kind.sample())) continue;
                int amount = view.amounts.getOrDefault(kind, 0);
                int baseline = stored.getOrDefault(kind, before == null ? amount : before.amounts.getOrDefault(kind, 0));
                changed[0] |= !stored.containsKey(kind) || stored.get(kind) != amount;
                stored.put(kind, amount);
                if (amount > baseline) arrivals.add(new Arrival(kind, amount - baseline));
            }
        });
        // Publish every snapshot before callbacks can query stock again.
        if (changed[0] && queue instanceof QueueState state) state.ccd$arrivalsChanged();
        for (var arrival : arrivals) queue.itemEnteredSystem(FluidStockItem.of(arrival.kind.sample()), arrival.amount);
    }
}
