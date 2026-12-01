package dev.ccd.gametest;

import dev.ccd.compat.FluidWorldEffects;
import dev.ccd.compat.ProcessingMedia;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FluidWorldEffectsTests {
    @GameTest(template="empty") public static void renamedMediaBurnScaldAndRestore(GameTestHelper h){
        var soul=h.spawn(net.minecraft.world.entity.EntityType.COW,2,2,2);
        FluidWorldEffects.apply(soul,dev.ccd.CCDFluids.HAUNTING_TYPE.get(),false);
        h.assertTrue(soul.isOnFire()&&soul.getHealth()<soul.getMaxHealth(),"Soulfire did not burn");
        var oil=ProcessingMedia.ALL.stream().filter(m->m.id.equals("smoking_fluid")).findFirst().orElseThrow();
        var target=h.spawn(net.minecraft.world.entity.EntityType.COW,3,2,2);
        FluidWorldEffects.apply(target,oil.type.get(),false);
        h.assertTrue(target.getHealth()==target.getMaxHealth()-1&&target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),"Oil did not scald and slow");
        var conduit=ProcessingMedia.ALL.stream().filter(m->m.id.equals("conduit_energy_fluid")).findFirst().orElseThrow();
        for(boolean mist:new boolean[]{false,true}){
            var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,4,2,2);
            if(mist)FluidWorldEffects.applyMist(cow,conduit.type.get());else FluidWorldEffects.apply(cow,conduit.type.get(),false);
            h.assertTrue(cow.getEffect(net.minecraft.world.effect.MobEffects.CONDUIT_POWER).getAmplifier()==0,"Conduit level was amplified");
            h.assertTrue(cow.getEffect(net.minecraft.world.effect.MobEffects.REGENERATION).getAmplifier()==0,"Regeneration missing or amplified");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void mistIsStrongerAndShorter(GameTestHelper h){
        var normal=h.spawn(net.minecraft.world.entity.EntityType.COW,4,2,2);
        FluidWorldEffects.apply(normal,dev.ccd.CCDFluids.HAUNTING_TYPE.get(),false);
        var normalSlow=normal.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(normalSlow!=null&&normalSlow.getAmplifier()==0&&normalSlow.getDuration()==60,"World/fan strength changed");
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,2,2,2);
        FluidWorldEffects.applyMist(cow,dev.ccd.CCDFluids.HAUNTING_TYPE.get());
        var slow=cow.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(slow!=null&&slow.getAmplifier()==2&&slow.getDuration()==30,"Soul mist must apply Slowness III for 1.5 seconds");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=150) public static void purificationHealsSlowlyAndExplosionPreservesBlocks(GameTestHelper h){
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,2,2,2);cow.setNoAi(true);cow.setHealth(5);
        var pure=ProcessingMedia.ALL.stream().filter(m->m.id.equals("purifying_solution")).findFirst().orElseThrow();
        FluidWorldEffects.apply(cow,pure.type.get(),true);
        h.assertTrue(cow.getHealth()==5,"Purification healed immediately");
        h.runAfterDelay(100,()->{
            FluidWorldEffects.apply(cow,pure.type.get(),true);
            h.assertTrue(cow.getHealth()==6,"Expected half-heart healing after five seconds");
            var target=h.spawn(net.minecraft.world.entity.EntityType.COW,4,2,4);target.setNoAi(true);
            var pos=new net.minecraft.core.BlockPos(4,1,4);h.setBlock(pos,net.minecraft.world.level.block.Blocks.GLASS);
            target.igniteForSeconds(10);
            var slurry=ProcessingMedia.ALL.stream().filter(m->m.id.equals("explosive_slurry")).findFirst().orElseThrow();
            FluidWorldEffects.apply(target,slurry.type.get(),true);
            h.assertTrue(h.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.GLASS),"Explosion destroyed glass");
            h.assertTrue(target.getDeltaMovement().lengthSqr()>0,"Explosion did not knock back target");h.succeed();
        });
    }
    @GameTest(template="empty") public static void contactEffectsAndPurification(GameTestHelper h){
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,2,2,2);cow.tickCount=20;
        cow.setDeltaMovement(1,.2,1);
        FluidWorldEffects.apply(cow,dev.ccd.CCDFluids.QUICKSAND_TYPE.get(),false);
        h.assertTrue(cow.getDeltaMovement().x<.4&&cow.getDeltaMovement().y==0,"Quicksand did not impede movement");
        cow.setDeltaMovement(1,.4,1);
        FluidWorldEffects.apply(cow,dev.ccd.CCDFluids.SLIME_TYPE.get(),false);
        h.assertTrue(cow.getDeltaMovement().y==.2&&cow.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),"Slime contact effect missing");
        FluidWorldEffects.apply(cow,dev.ccd.CCDFluids.HAUNTING_TYPE.get(),false);
        h.assertTrue(cow.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS),"Soul fluid contact effect missing");
        cow.clearFire();
        for(var medium:ProcessingMedia.ALL){
            if(medium.id.equals("seething_reagent"))continue;
            FluidWorldEffects.apply(cow,medium.type.get(),false);
            switch(medium.id){
                case "soul_stripping_reagent" -> h.assertTrue(!cow.hasEffect(net.minecraft.world.effect.MobEffects.WITHER),"Soul fluid retained harmful effects");
                case "explosive_slurry" -> h.assertTrue(cow.hasEffect(net.minecraft.world.effect.MobEffects.POISON),"Slurry effect missing");
                case "resonant_solution" -> h.assertTrue(cow.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING),"Resonance effect missing");
                case "sculk_suspension" -> h.assertTrue(cow.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS),"Sculk effect missing");
                case "purifying_solution" -> h.assertTrue(cow.getActiveEffects().stream().noneMatch(e->e.getEffect().value().getCategory()==net.minecraft.world.effect.MobEffectCategory.HARMFUL),"Purification did not remove harmful effects");
            }
        }
        h.succeed();
    }
}
