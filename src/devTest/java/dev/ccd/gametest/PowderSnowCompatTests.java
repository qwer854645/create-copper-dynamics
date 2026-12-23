package dev.ccd.gametest;

import dev.ccd.CCDFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class PowderSnowCompatTests {
    @GameTest(template="empty") public static void snowMediaHaveBottomlessOptIn(GameTestHelper h){
        var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLUID,ResourceLocation.parse("create:bottomless/allow"));
        h.assertTrue(CCDFluids.POWDER_SNOW.get().is(tag)&&CCDFluids.FLOWING_POWDER_SNOW.get().is(tag),"CCD snow not opted into bottomless sources");
        for(var name:java.util.List.of("slush","flowing_slush")){
            var id=ResourceLocation.fromNamespaceAndPath("createcraftedbeginning",name);
            if(BuiltInRegistries.FLUID.containsKey(id))h.assertTrue(BuiltInRegistries.FLUID.get(id).is(tag),"Compatible snow missing bottomless tag");
        }h.succeed();
    }
    @GameTest(template="empty")
    public static void bucketAndWorldPickupUseSelectedSnowFluid(GameTestHelper h){
        var external=ResourceLocation.fromNamespaceAndPath("createcraftedbeginning","slush");
        var expected=BuiltInRegistries.FLUID.containsKey(external)?BuiltInRegistries.FLUID.get(external)
            :CCDFluids.POWDER_SNOW.get();
        h.assertTrue(CCDFluids.powderSnow()==expected,"Wrong preferred snow fluid");
        var bucket=new ItemStack(Items.POWDER_SNOW_BUCKET).getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(bucket!=null && bucket.getFluidInTank(0).getFluid()==expected,"Bucket and world snow disagree");
        var pos=new BlockPos(2,1,2);h.setBlock(pos,Blocks.POWDER_SNOW);
        var pickup=new dev.ccd.content.PowderSnowPickupHandler(h.getLevel(),h.absolutePos(pos));
        var simulated=pickup.drain(1000,FluidAction.SIMULATE);
        h.assertTrue(simulated.getFluid()==expected && simulated.getAmount()==1000,"Wrong simulated snow pickup");
        h.assertTrue(h.getBlockState(pos).is(Blocks.POWDER_SNOW),"Simulation removed snow");
        var drained=pickup.drain(1000,FluidAction.EXECUTE);
        h.assertTrue(drained.getFluid()==expected && drained.getAmount()==1000 && h.getBlockState(pos).isAir(),"Wrong executed snow pickup");
        h.assertTrue(CCDFluids.isPowderSnow(expected),"Preferred snow not recognized for processing");
        h.succeed();
    }
}
