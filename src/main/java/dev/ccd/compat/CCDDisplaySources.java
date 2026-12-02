package dev.ccd.compat;

import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import dev.ccd.CCDFeatures;
import dev.ccd.CopperDynamics;
import dev.ccd.content.FlowMeterBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Only dedicated measuring devices expose direct display-link sources. */
public final class CCDDisplaySources {
    private static final DeferredRegister<DisplaySource> SOURCES=DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE,"ccd");
    public static final java.util.function.Supplier<DisplaySource> FLOW_RATE=SOURCES.register("flow_rate",Reading::new);
    public static void register(IEventBus bus){SOURCES.register(bus);}
    public static void setup(){
        DisplaySource.BY_BLOCK.add(CopperDynamics.FLOW_METER.get(),FLOW_RATE.get());
        DisplaySource.BY_BLOCK.add(CopperDynamics.FLUID_GAUGE.get(),AllDisplaySources.GAUGE_STATUS.get());
    }
    public static MutableComponent readFlow(DisplayLinkContext context){
        var level=context.level();var pos=context.getSourcePos();
        if(!CCDFeatures.enabled(level.getBlockState(pos)))return Component.empty();
        return level.getBlockEntity(pos) instanceof FlowMeterBlockEntity meter
            ?Component.literal(meter.flowRate+" ").append(Component.translatable("ccd.unit.flow")):Component.empty();
    }
    private static final class Reading extends SingleLineDisplaySource {
        @Override protected MutableComponent provideLine(DisplayLinkContext context,DisplayTargetStats stats){return readFlow(context);}
        @Override protected boolean allowsLabeling(DisplayLinkContext context){return true;}
        @Override public Component getName(){return Component.translatable("ccd.display_source.flow_rate");}
    }
}
