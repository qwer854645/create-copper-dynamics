package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.atomizing.AtomizingRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class AquaticBiotechCompatTests {
    @GameTest(template="empty")
    public static void optionalMediaUseExtensibleCandidates(GameTestHelper h){
        var glue=new FluidStack(dev.ccd.CCDFluids.SLIME.get(),1000);
        h.assertTrue(AtomizingRules.candidates(h.getLevel(),glue).stream().filter(s->s.type()==CopperDynamics.BULK_GLUING.get()).count()==1,"Gluing tag duplicated native mode");
        for(String path:java.util.List.of("liquid_living_slime","liquid_living_slime_flowing")){
            var id=ResourceLocation.fromNamespaceAndPath("create_biotech",path);
            if(BuiltInRegistries.FLUID.containsKey(id))h.assertTrue(AtomizingRules.candidates(h.getLevel(),new FluidStack(BuiltInRegistries.FLUID.get(id),1000)).stream()
                .anyMatch(s->s.type()==CopperDynamics.BULK_GLUING.get()),"Living slime cannot glue: "+id);
        }
        var registry=com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE;
        var channeling=ResourceLocation.parse("create_aquatic_ambitions:channeling");
        if(registry.containsKey(channeling))for(var medium:dev.ccd.compat.ProcessingMedia.ALL)if(medium.id.equals("conduit_energy_fluid"))
            h.assertTrue(AtomizingRules.candidates(h.getLevel(),new FluidStack(medium.source.get(),1000)).stream()
                .anyMatch(s->s.type()==registry.get(channeling)),"Conduit medium lacks channeling");
        h.succeed();
    }
}
