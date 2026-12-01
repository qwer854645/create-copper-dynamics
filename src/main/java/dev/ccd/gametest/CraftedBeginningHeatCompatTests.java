package dev.ccd.gametest;

import com.simibubi.create.api.registry.SimpleRegistry;
import dev.ccd.compat.CraftedBeginningHeatCompat;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class CraftedBeginningHeatCompatTests {
    @GameTest(template="empty") public static void inheritedBurnersReceiveHeatWithoutReplacingSpecializedHandlers(GameTestHelper h){
        var registry=SimpleRegistry.<net.minecraft.world.level.block.Block,Object>create();
        var nativeBurner=com.simibubi.create.AllBlocks.BLAZE_BURNER.get();
        var tank=dev.ccd.CopperDynamics.TANK_BURNER.get();
        Object specialized=new Object(),handler=new Object();registry.register(nativeBurner,specialized);
        var blocks=java.util.List.of(nativeBurner,tank,net.minecraft.world.level.block.Blocks.STONE);
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(registry,handler,blocks)==1,"Wrong inherited burner count");
        h.assertTrue(registry.get(tank)==handler,"Tank burner not registered");
        h.assertTrue(registry.get(nativeBurner)==specialized,"Specialized handler replaced");
        h.assertTrue(registry.get(net.minecraft.world.level.block.Blocks.STONE)==null,"Non-burner registered");
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(registry,handler,blocks)==0,"Repeated registration not idempotent");
        h.succeed();
    }
}
