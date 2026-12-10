package dev.ccd.logistics;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidGaugeBehaviour;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Per-slot extension point. Active third-party panels retain their owning behaviour. */
public final class MixedGaugeHost {
    public record Type(Item item, BiFunction<FactoryPanelBlockEntity, PanelSlot, FactoryPanelBehaviour> factory) {}
    private static final Map<ResourceLocation, Type> TYPES = new LinkedHashMap<>();
    private MixedGaugeHost() {}

    public static void register(ResourceLocation id, Item item,
        BiFunction<FactoryPanelBlockEntity, PanelSlot, FactoryPanelBehaviour> factory) {
        if (TYPES.putIfAbsent(id, new Type(item, factory)) != null)
            throw new IllegalArgumentException("Duplicate gauge type " + id);
    }

    private static void builtins() {
        TYPES.putIfAbsent(ResourceLocation.parse("create:item"), new Type(AllBlocks.FACTORY_GAUGE.get().asItem(), FactoryPanelBehaviour::new));
        TYPES.putIfAbsent(ResourceLocation.parse("ccd:fluid"), new Type(CopperDynamics.FLUID_GAUGE_ITEM.get(), FluidGaugeBehaviour::new));
    }

    public static ResourceLocation type(ItemStack stack) {
        builtins();
        for (var entry : TYPES.entrySet()) if (stack.is(entry.getValue().item())) return entry.getKey();
        return null;
    }

    public static boolean isPanelItem(ItemStack stack) {
        if (type(stack) != null) return true;
        try { stack.getItem().getClass().getMethod("gaugeTypeId"); return true; }
        catch (NoSuchMethodException ignored) {}
        try {
            stack.getItem().getClass().getMethod("applyToSlot", FactoryPanelBlockEntity.class, PanelSlot.class, java.util.UUID.class);
            return true;
        } catch (NoSuchMethodException ignored) { return false; }
    }

    public static ItemStack item(FactoryPanelBehaviour panel) {
        if(panel==null)return ItemStack.EMPTY;
        if (panel instanceof FluidGaugeBehaviour) return new ItemStack(CopperDynamics.FLUID_GAUGE_ITEM.get());
        if (panel.getClass() == FactoryPanelBehaviour.class) return AllBlocks.FACTORY_GAUGE.asStack();
        // Deployer and other panel frameworks expose their own identity. Read the
        // public contract without assuming their NBT layout or copying behaviour.
        try {
            var value = panel.getClass().getMethod("getItem").invoke(panel);
            if (value instanceof Item item) return new ItemStack(item);
        } catch (ReflectiveOperationException ignored) {}
        try {
            if (Boolean.FALSE.equals(panel.getClass().getMethod("isResourceGauge").invoke(panel)))
                return AllBlocks.FACTORY_GAUGE.asStack();
        } catch (ReflectiveOperationException ignored) {}
        try {
            var optional=(java.util.Optional<?>)panel.getClass().getMethod("registeredType").invoke(panel);
            if(optional.isPresent()) {
                var supplier=(java.util.function.Supplier<?>)optional.get().getClass().getMethod("item").invoke(optional.get());
                if(supplier.get() instanceof Item item)return new ItemStack(item);
            }
        } catch(ReflectiveOperationException ignored) {}
        return ItemStack.EMPTY;
    }

    public static boolean replace(FactoryPanelBlockEntity host, PanelSlot slot, ResourceLocation id) {
        builtins();
        var type = TYPES.get(id);
        var old = host.panels.get(slot);
        if (type == null || old == null || old.isActive()) return false;
        // This slot is empty; active panels must be removed by their owning framework.
        var replacement = type.factory().apply(host, slot);
        host.removeBehaviour(old.getType());
        host.panels.put(slot, replacement);
        host.attachBehaviourLate(replacement);
        host.lastShape = null;
        host.redraw = true;
        return true;
    }

    public static boolean managed(FactoryPanelBlockEntity host) {
        return host.panels.values().stream().anyMatch(p -> p.isActive() && p instanceof FluidGaugeBehaviour);
    }

    public static boolean hasTypes(FactoryPanelBlockEntity host) {
        return host instanceof dev.ccd.content.FluidGaugeBlockEntity || managed(host);
    }

    public static void restore(FactoryPanelBlockEntity host, net.minecraft.nbt.CompoundTag tag) {
        builtins();
        if (!tag.contains("CCDGaugeTypes") && !tag.contains("CCDGaugeItems")) return;
        var types = tag.getCompound("CCDGaugeTypes");
        var foreign = tag.getCompound("CCDGaugeItems");
        for (var slot : PanelSlot.values()) {
            var id = ResourceLocation.tryParse(types.getString(slot.name()));
            if (id == null || !TYPES.containsKey(id)) {
                var itemId=ResourceLocation.tryParse(foreign.getString(slot.name()));
                if(itemId!=null)restoreForeign(host,slot,net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId));
                continue;
            }
            var old = host.panels.get(slot);
            if (old == null) continue;
            if (id.equals(type(item(old)))) continue;
            // NBT is about to restore active state and connections into the new behaviour.
            if (old.isActive()) old.active = false;
            replace(host, slot, id);
        }
    }

    public static void save(FactoryPanelBlockEntity host, net.minecraft.nbt.CompoundTag tag) {
        if(!hasTypes(host))return;
        var types = new net.minecraft.nbt.CompoundTag();
        var foreign = new net.minecraft.nbt.CompoundTag();
        for (var slot : PanelSlot.values()) {
            var id = type(item(host.panels.get(slot)));
            if (id != null) types.putString(slot.name(), id.toString());
            else {
                var stack=item(host.panels.get(slot));
                if(!stack.isEmpty())foreign.putString(slot.name(),net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            }
        }
        if (!types.isEmpty()) tag.put("CCDGaugeTypes", types);
        if (!foreign.isEmpty()) tag.put("CCDGaugeItems",foreign);
    }
    private static void restoreForeign(FactoryPanelBlockEntity host,PanelSlot slot,Item item) {
        var old=host.panels.get(slot);
        if(old==null||item(old).is(item))return;
        try {
            var id=item.getClass().getMethod("gaugeTypeId").invoke(item);
            var hooks=Class.forName("com.yision.fluidlogistics.content.logistics.factoryGauge.FactoryGaugeHostHooks");
            old.active=false;
            hooks.getMethod("addPanelOfType",FactoryPanelBlockEntity.class,PanelSlot.class,java.util.UUID.class,ResourceLocation.class)
                .invoke(null,host,slot,null,id);
        } catch(NoSuchMethodException|ClassNotFoundException ignored) {
            try {
                var apply=item.getClass().getMethod("applyToSlot",FactoryPanelBlockEntity.class,PanelSlot.class,java.util.UUID.class);
                old.active=false;
                apply.invoke(item,host,slot,null);
            }
            catch(NoSuchMethodException absent) { /* Leave unknown types to their owning framework. */ }
            catch(ReflectiveOperationException error){throw new IllegalStateException("Gauge restore API failed",error);}
        } catch(ReflectiveOperationException error){throw new IllegalStateException("Gauge restore API failed",error);}
    }
}
