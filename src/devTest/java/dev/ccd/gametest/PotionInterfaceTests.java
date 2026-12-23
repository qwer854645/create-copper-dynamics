package dev.ccd.gametest;

import dev.ccd.content.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.fluids.FluidStack;
import com.simibubi.create.content.fluids.potion.PotionFluid;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class PotionInterfaceTests {
    @GameTest(template="empty") public static void potionNamesSeparateDurationAndStrength(GameTestHelper h) {
        var normal=PotionFluid.of(1000,new PotionContents(Potions.SWIFTNESS),PotionFluid.BottleType.REGULAR);
        var longer=PotionFluid.of(1000,new PotionContents(Potions.LONG_SWIFTNESS),PotionFluid.BottleType.REGULAR);
        var stronger=PotionFluid.of(1000,new PotionContents(Potions.STRONG_SWIFTNESS),PotionFluid.BottleType.REGULAR);
        var a=FluidStockItem.of(normal);var b=FluidStockItem.of(longer);var c=FluidStockItem.of(stronger);
        h.assertTrue(!ItemStack.isSameItemSameComponents(a,b)&&!ItemStack.isSameItemSameComponents(a,c),"Potion identities merged");
        h.assertTrue(!a.getHoverName().equals(b.getHoverName())&&!a.getHoverName().equals(c.getHoverName()),"Potion names hide duration or strength");
        h.assertTrue(a.getHoverName().getString().contains("3:00")&&b.getHoverName().getString().contains("8:00"),"Potion duration missing");
        var water=new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
        h.assertTrue(FluidStockItem.of(water).getHoverName().equals(water.getHoverName()),"Plain fluid has extra marker");h.succeed();
    }
    @GameTest(template="empty") public static void creativeBrassBucketEmptiesPotionIntoTank(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);h.setBlock(pos,com.simibubi.create.AllBlocks.FLUID_TANK.getDefaultState());
        h.runAfterDelay(3,()->{
            var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
            player.getAbilities().instabuild=true;player.setShiftKeyDown(false);
            var fluid=PotionFluid.of(2000,new PotionContents(Potions.LONG_SWIFTNESS),PotionFluid.BottleType.REGULAR);
            var bucket=new ItemStack(dev.ccd.CopperDynamics.BRASS_BUCKET.get());
            var itemHandler=bucket.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
            itemHandler.fill(fluid,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            player.setItemInHand(InteractionHand.MAIN_HAND,itemHandler.getContainer());
            var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos)),Direction.UP,h.absolutePos(pos),false);
            var context=new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,hit);
            var result=((CopperBucketItem)bucket.getItem()).useOn(context);
            h.assertTrue(result.consumesAction(),"Creative potion empty failed");
            h.assertTrue(CopperBucketItem.contents(player.getMainHandItem()).isEmpty(),"Creative bucket restored old fluid");
            var target=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),Direction.UP);
            h.assertTrue(target!=null&&target.getFluidInTank(0).getAmount()==2000&&FluidStack.isSameFluidSameComponents(target.getFluidInTank(0),fluid),"Tank lost potion components or amount");
            player.setShiftKeyDown(false);player.getAbilities().instabuild=false;h.succeed();
        });
    }
}
