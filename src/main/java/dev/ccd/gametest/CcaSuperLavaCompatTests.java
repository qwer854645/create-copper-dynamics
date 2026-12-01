package dev.ccd.gametest;

import net.minecraft.gametest.framework.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class CcaSuperLavaCompatTests {
    @GameTest(template="empty") public static void ccaBurnerUsesSuperLavaAndProvidesCcbSuperheat(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("createaddition")){h.succeed();return;}
        var block=BuiltInRegistries.BLOCK.stream().filter(b->b.getClass().getName().equals("com.mrh0.createaddition.blocks.liquid_blaze_burner.LiquidBlazeBurnerBlock")).findFirst().orElseThrow();
        var pos=new BlockPos(3,2,3);h.setBlock(pos,block.defaultBlockState());
        var be=h.getBlockEntity(pos);var type=be.getClass();
        var port=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),null);
        h.assertTrue(port!=null,"CCA burner fluid port missing");
        var fluid=new FluidStack(dev.ccd.compat.ProcessingMedia.ALL.getFirst().source.get(),1000);
        h.assertTrue(port.fill(fluid,FluidAction.SIMULATE)==1000&&port.getFluidInTank(0).isEmpty(),"CCA simulation changed fluid");
        h.assertTrue(port.fill(fluid,FluidAction.EXECUTE)==1000,"CCA rejected superheated lava");
        try{
            type.getMethod("burningTick").invoke(be);
            h.assertTrue(port.getFluidInTank(0).getAmount()==900,"CCA did not consume native 100 mB batch");
            h.assertTrue((Integer)type.getMethod("getRemainingBurnTime").invoke(be)==320,"CCA batch burn time differs from 160 sec/bucket");
            h.assertTrue(h.getBlockState(pos).getValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL)==com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING,"CCA did not superheat");
            if(net.neoforged.fml.ModList.get().isLoaded("createcraftedbeginning")){
                var api=Class.forName("net.ty.createcraftedbeginning.api.thermoregulatorhandlers.AirtightThermoregulatorHandler");
                @SuppressWarnings("unchecked") var registry=(com.simibubi.create.api.registry.SimpleRegistry<net.minecraft.world.level.block.Block,Object>)api.getField("REGISTRY").get(null);
                var handler=registry.get(block);h.assertTrue(handler!=null,"CCA burner not recognized by CCB");
                float heat=(Float)api.getMethod("getHeat",net.minecraft.world.level.Level.class,BlockPos.class,net.minecraft.world.level.block.state.BlockState.class).invoke(handler,h.getLevel(),h.absolutePos(pos),h.getBlockState(pos));
                h.assertTrue(heat==3f,"CCB did not recognize CCA superheat: "+heat);
            }
            h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
}
