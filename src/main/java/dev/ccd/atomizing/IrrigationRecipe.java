package dev.ccd.atomizing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ccd.CopperDynamics;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import java.util.List;
import java.util.Optional;

/** Block application only. Entity effects/scripts remain in ccd:atomizing recipes. */
public record IrrigationRecipe(FluidIngredient fluid,ResourceLocation target,boolean targetTag,String action,
    int interval,int priority,Optional<BlockState> result,List<String> copyProperties) implements Recipe<RecipeInput> {
    public static final MapCodec<IrrigationRecipe> CODEC=RecordCodecBuilder.<IrrigationRecipe>mapCodec(i->i.group(
        FluidIngredient.CODEC_NON_EMPTY.fieldOf("fluid").forGetter(IrrigationRecipe::fluid),
        ResourceLocation.CODEC.fieldOf("target").forGetter(IrrigationRecipe::target),
        Codec.BOOL.optionalFieldOf("target_tag",false).forGetter(IrrigationRecipe::targetTag),
        Codec.STRING.validate(value->List.of("bonemeal","extinguish","ignite","transform").contains(value)
            ?com.mojang.serialization.DataResult.success(value):com.mojang.serialization.DataResult.error(()->"Unknown irrigation action: "+value))
            .fieldOf("action").forGetter(IrrigationRecipe::action),
        Codec.intRange(1,72000).optionalFieldOf("interval",100).forGetter(IrrigationRecipe::interval),
        Codec.INT.optionalFieldOf("priority",0).forGetter(IrrigationRecipe::priority),
        BlockState.CODEC.optionalFieldOf("result").forGetter(IrrigationRecipe::result),
        Codec.STRING.listOf().optionalFieldOf("copy_properties",List.of()).forGetter(IrrigationRecipe::copyProperties)
    ).apply(i,IrrigationRecipe::new)).validate(rule->rule.action().equals("transform")&&rule.result().isEmpty()
        ?com.mojang.serialization.DataResult.error(()->"Irrigation transform requires a result block state")
        :com.mojang.serialization.DataResult.success(rule));
    @Override public boolean matches(RecipeInput input,Level level){return false;}
    @Override public ItemStack assemble(RecipeInput input,HolderLookup.Provider registries){return ItemStack.EMPTY;}
    @Override public boolean canCraftInDimensions(int width,int height){return false;}
    @Override public ItemStack getResultItem(HolderLookup.Provider registries){return ItemStack.EMPTY;}
    @Override public boolean isSpecial(){return true;}
    @Override public RecipeType<?> getType(){return CopperDynamics.IRRIGATION_TYPE.get();}
    @Override public RecipeSerializer<?> getSerializer(){return CopperDynamics.IRRIGATION_SERIALIZER.get();}
    public static final class Serializer implements RecipeSerializer<IrrigationRecipe>{
        @Override public MapCodec<IrrigationRecipe> codec(){return CODEC;}
        @Override public StreamCodec<RegistryFriendlyByteBuf,IrrigationRecipe> streamCodec(){return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());}
    }
}
