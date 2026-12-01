package dev.ccd.gametest;

import dev.ccd.compat.ProcessingMedia;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class SuperLavaFuelTests {
    @GameTest(template="empty") public static void superLavaIsStandardBucketFuelAndNativeSpecialBurnerFuel(GameTestHelper h){
        var bucket=new ItemStack(ProcessingMedia.ALL.getFirst().bucket.get());
        for(var type:java.util.List.of(RecipeType.SMELTING,RecipeType.BLASTING,RecipeType.SMOKING)){
            int expected=new ItemStack(Items.LAVA_BUCKET).getBurnTime(type);
            h.assertTrue(expected>0&&bucket.getBurnTime(type)==expected,"Standard fuel lookup differs from lava bucket: "+type);
        }
        h.assertTrue(bucket.getCraftingRemainingItem().is(Items.BUCKET),"Fuel lost empty bucket remainder");
        var pos=new net.minecraft.core.BlockPos(2,2,2);
        h.setBlock(pos,com.simibubi.create.AllBlocks.BLAZE_BURNER.getDefaultState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SMOULDERING));
        var burner=(com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity)h.getBlockEntity(pos);
        var result=com.simibubi.create.content.processing.burner.BlazeBurnerBlock.tryInsert(h.getBlockState(pos),h.getLevel(),h.absolutePos(pos),bucket,false,false,false);
        h.assertTrue(result.getResult().consumesAction(),"Native burner rejected standard registered fuel");
        h.assertTrue(burner.getHeatLevelFromBlock()==com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING,"Standard fuel registration downgraded special heat");
        h.assertTrue(burner.getRemainingBurnTime()==3200,"Native special fuel duration changed");h.succeed();
    }
}
