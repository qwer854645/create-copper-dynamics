package dev.ccd.compat;

import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import dev.ccd.CCDFeatures;
import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Direct readings use owned storage or the device's explicit access interface. */
public final class CCDDisplaySources {
    private static final DeferredRegister<DisplaySource> SOURCES=DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE,"ccd");
    public static final java.util.function.Supplier<DisplaySource> FLUID_AMOUNT=SOURCES.register("fluid_amount",()->new Reading(false));
    public static final java.util.function.Supplier<DisplaySource> FLOW_RATE=SOURCES.register("flow_rate",()->new Reading(true));
    public static void register(IEventBus bus){SOURCES.register(bus);}
    public static void setup(){
        for(var block:java.util.List.of(CopperDynamics.SMART_FLUID_TANK.get(),CopperDynamics.HORIZONTAL_SMART_TANK.get(),
            CopperDynamics.FLUID_BASIN.get(),CopperDynamics.BUFFER_PUMP.get(),CopperDynamics.FLUID_ATOMIZER.get(),
            CopperDynamics.TANK_BURNER.get(),CopperDynamics.FLUID_SOURCE_VAULT.get(),CopperDynamics.CREATIVE_DELIVERY_TANK.get(),
            CopperDynamics.FLUID_ACCESS_PORT.get(),CopperDynamics.FLUID_BRIDGE.get(),CopperDynamics.FLUID_HATCH.get(),CopperDynamics.SMART_FLUID_HATCH.get()))
            DisplaySource.BY_BLOCK.add(block,FLUID_AMOUNT.get());
        DisplaySource.BY_BLOCK.add(CopperDynamics.FLOW_METER.get(),FLOW_RATE.get());
        DisplaySource.BY_BLOCK.add(CopperDynamics.FLUID_GAUGE.get(),AllDisplaySources.GAUGE_STATUS.get());
        DisplaySource.BY_BLOCK.add(CopperDynamics.SMART_FLUID_TANK.get(),AllDisplaySources.BOILER.get());
    }
    public static MutableComponent read(DisplayLinkContext context,boolean flow){
        var level=context.level();var pos=context.getSourcePos();var state=level.getBlockState(pos);
        if(!CCDFeatures.enabled(state))return Component.empty();
        var entity=level.getBlockEntity(pos);
        if(flow)return entity instanceof FlowMeterBlockEntity meter
            ?Component.literal(meter.flowRate+" ").append(Component.translatable("ccd.unit.flow")):Component.empty();
        if(entity instanceof CreativeDeliveryTankBlockEntity source)
            return source.displayFluid().isEmpty()?Component.literal("0 mB"):Component.translatable("ccd.display_source.infinite");
        if(state.getBlock() instanceof FluidSourceVaultBlock){
            var vault=FluidSourceVaultBlock.controller(level,pos);
            if(vault==null)return Component.empty();
            return vault.isInfinite()?Component.translatable("ccd.display_source.infinite")
                :Component.literal(com.simibubi.create.foundation.utility.FluidFormatter.asString(vault.tank.getFluidAmount(),false));
        }
        IFluidHandler handler=entity instanceof FluidHatchBlockEntity hatch?hatch.interactionHandler(null)
            :entity instanceof dev.ccd.api.OpenFluidPort port?port.openFluidHandler()
            :level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,pos,null);
        if(handler==null)return Component.empty();
        long amount=0;
        for(int slot=0;slot<handler.getTanks();slot++)amount+=handler.getFluidInTank(slot).getAmount();
        return Component.literal(com.simibubi.create.foundation.utility.FluidFormatter.asString(amount,false));
    }
    private static final class Reading extends SingleLineDisplaySource {
        private final boolean flow;
        Reading(boolean flow){this.flow=flow;}
        @Override protected MutableComponent provideLine(DisplayLinkContext context,DisplayTargetStats stats){return read(context,flow);}
        @Override protected boolean allowsLabeling(DisplayLinkContext context){return true;}
        @Override public Component getName(){return Component.translatable(flow?"ccd.display_source.flow_rate":"ccd.display_source.fluid_amount");}
    }
}
