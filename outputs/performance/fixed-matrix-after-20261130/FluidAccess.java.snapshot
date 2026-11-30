package dev.ccd.logistics;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.ccd.content.FluidAccessBlock;
import dev.ccd.content.FluidAccessBlockEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Bounded, sided resolution; forwarding blocks never own a copy of their source fluids. */
public final class FluidAccess {
    public record Source(BlockPos identity, IFluidHandler handler, Predicate<FluidStack> filter) {}
    private static final ThreadLocal<Set<BlockPos>> ACTIVE = ThreadLocal.withInitial(HashSet::new);
    public static boolean hasDirectContainer(Level level, BlockPos origin, Direction end) {
        BlockPos target = origin.relative(end);
        return level.hasChunkAt(target) && !(level.getBlockEntity(target) instanceof FluidAccessBlockEntity)
            && level.getCapability(Capabilities.FluidHandler.BLOCK, target, end.getOpposite()) != null;
    }
    public static List<Source> resolve(Level level, BlockPos pos, Direction side) {
        return resolve(level, pos, side, new HashSet<>(), 0);
    }
    private static List<Source> resolve(Level level, BlockPos pos, Direction side, Set<BlockPos> visited, int depth) {
        if (level == null || depth > 16 || !level.hasChunkAt(pos) || !visited.add(pos)) return List.of();
        try {
            return resolveLoaded(level, pos, side, visited, depth);
        } finally {
            // Share one path set across branches without retaining a sibling's visited nodes.
            visited.remove(pos);
        }
    }
    private static List<Source> resolveLoaded(Level level, BlockPos pos, Direction side, Set<BlockPos> visited, int depth) {
        var sourceState = level.getBlockState(pos);
        if (!dev.ccd.CCDFeatures.enabled(sourceState)) return List.of();
        var entity = level.getBlockEntity(pos);
        if (entity instanceof FluidAccessBlockEntity access) {
            if (depth != 0 || level.hasNeighborSignal(pos)) return List.of();
            var state = access.getBlockState();
            var block = (FluidAccessBlock) state.getBlock();
            var facing = state.getValue(FluidAccessBlock.FACING);
            if (block.isBridge()) {
                var result = new ArrayList<Source>();
                var identities = new HashSet<BlockPos>();
                Direction negative = Direction.fromAxisAndDirection(facing.getAxis(), Direction.AxisDirection.NEGATIVE);
                for (var end : List.of(negative, negative.getOpposite())) {
                    for (var source : resolve(level, pos.relative(end), end.getOpposite(), visited, depth+1))
                        if (identities.add(source.identity()))
                            result.add(new Source(source.identity(), source.handler(), fluid -> source.filter().test(fluid) && access.accepts(end, fluid)));
                }
                // Prefer the first sided view of an identical native controller.
                // Do not sum the same physical tanks through two proxy entrances.
                return List.copyOf(result);
            }
            var attached = pos.relative(facing.getOpposite());
            if (!level.hasChunkAt(attached) || level.getBlockEntity(attached) instanceof FluidAccessBlockEntity) return List.of();
            return resolve(level, pos.relative(facing.getOpposite()), facing, visited, depth+1);
        }
        var active = ACTIVE.get();
        if (active.size() >= 32 || !active.add(pos)) return List.of();
        try {
            var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            if (handler == null) return List.of();
            // Vault shells expose the controller's one tank even without their
            // own block entity. Count and exclude that physical inventory once.
            BlockPos identity = sourceState.getBlock() instanceof dev.ccd.content.FluidSourceVaultBlock
                ? dev.ccd.content.FluidSourceVaultBlock.root(pos,sourceState)
                : entity instanceof FluidTankBlockEntity tank ? tank.getController() : pos.immutable();
            return List.of(new Source(identity, handler, fluid -> true));
        } finally { active.remove(pos); if (active.isEmpty()) ACTIVE.remove(); }
    }

    public static IFluidHandler handler(java.util.function.Supplier<List<Source>> supplier) {
        return new IFluidHandler() {
            private final ThreadLocal<Boolean> active = ThreadLocal.withInitial(() -> false);
            private List<Source> sources() { return supplier.get(); }
            @Override public int getTanks() {
                int total = 0;
                for (var source : sources()) total += source.handler().getTanks();
                return total;
            }
            @Override public FluidStack getFluidInTank(int tank) {
                if (tank < 0) return FluidStack.EMPTY;
                for (var source : sources()) {
                    int slots = source.handler().getTanks();
                    if (tank >= slots) { tank -= slots; continue; }
                    var fluid = source.handler().getFluidInTank(tank).copy();
                    return source.filter().test(fluid) ? fluid : FluidStack.EMPTY;
                }
                return FluidStack.EMPTY;
            }
            @Override public int getTankCapacity(int tank) {
                if (tank < 0) return 0;
                for (var source : sources()) {
                    int slots = source.handler().getTanks();
                    if (tank >= slots) { tank -= slots; continue; }
                    return source.handler().getTankCapacity(tank);
                }
                return 0;
            }
            @Override public boolean isFluidValid(int tank, FluidStack fluid) {
                if (tank < 0) return false;
                for (var source : sources()) {
                    int slots = source.handler().getTanks();
                    if (tank >= slots) { tank -= slots; continue; }
                    return source.filter().test(fluid) && source.handler().isFluidValid(tank, fluid);
                }
                return false;
            }
            @Override public int fill(FluidStack fluid, FluidAction action) {
                if (fluid.isEmpty() || active.get()) return 0;
                active.set(true);
                try {
                    int remaining=fluid.getAmount(); var used=new HashSet<BlockPos>(); var sources=sources();
                    for (var s:sources) {
                        if (remaining<=0 || used.contains(s.identity()) || !s.filter().test(fluid)) continue;
                        int filled=s.handler().fill(fluid.copyWithAmount(remaining),action);
                        // Visit each source once even when an active endpoint changes
                        // its displayed contents between simulation and execution.
                        used.add(s.identity());
                        if(filled>0) remaining-=Math.min(remaining,filled);
                    }
                    return fluid.getAmount()-remaining;
                } finally { active.remove(); }
            }
            @Override public FluidStack drain(FluidStack wanted, FluidAction action) {
                if(wanted.isEmpty() || active.get()) return FluidStack.EMPTY;
                active.set(true);
                try {
                    int remaining=wanted.getAmount(); var used=new HashSet<BlockPos>();
                    for(var s:sources()) {
                        if(remaining<=0 || used.contains(s.identity()) || !s.filter().test(wanted)) continue;
                        var drained=s.handler().drain(wanted.copyWithAmount(remaining),action);
                        if(!drained.isEmpty() && FluidStack.isSameFluidSameComponents(wanted,drained)) { remaining-=Math.min(remaining,drained.getAmount()); used.add(s.identity()); }
                    }
                    return remaining==wanted.getAmount()?FluidStack.EMPTY:wanted.copyWithAmount(wanted.getAmount()-remaining);
                } finally { active.remove(); }
            }
            @Override public FluidStack drain(int amount, FluidAction action) {
                if(amount<=0 || active.get()) return FluidStack.EMPTY;
                for(var s:sources()) for(int i=0;i<s.handler().getTanks();i++) {
                    var fluid=s.handler().getFluidInTank(i);
                    if(fluid.isEmpty() || !s.filter().test(fluid)) continue;
                    var result=drain(fluid.copyWithAmount(amount),action);
                    if(!result.isEmpty()) return result;
                }
                return FluidStack.EMPTY;
            }
        };
    }
}
