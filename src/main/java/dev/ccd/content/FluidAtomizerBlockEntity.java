package dev.ccd.content;

import java.util.List;
import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.content.fluids.FluidFX;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import dev.ccd.CopperDynamics;
import dev.ccd.CCDTooltip;
import dev.ccd.api.AtomizerScripts;
import dev.ccd.atomizing.AtomizerProcessing;
import dev.ccd.atomizing.AtomizingRecipe;
import dev.ccd.atomizing.AtomizingRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Native fan plus a paid medium, not a separate item-processing or airflow implementation. */
public final class FluidAtomizerBlockEntity extends EncasedFanBlockEntity {
    public static final int CAPACITY = 4000;
    private SmartFluidTankBehaviour tank;
    private FluidStack lookupFluid = FluidStack.EMPTY, activeFluid = FluidStack.EMPTY;
    private AtomizingRules.Selection selected, active;
    private FanProcessingType clientType;
    private long lookupRevision = -1, activeRevision = -1, paidUntil, nextEntityPulse;
    private boolean mistActive, paidMist;
    private String processingContext = "";
    private String selectedProcessing="";
    private final java.util.Map<BlockPos,Integer> fertilizerExposure=new java.util.HashMap<>();
    public String selectedProcessing(){return selectedProcessing;}
    private AtomizingRules.Selection chooseProcessing(FluidStack fluid){
        var options=AtomizingRules.candidates(level,fluid);
        return options.stream().filter(option->processingId(option).equals(selectedProcessing)).findFirst()
            .orElse(options.isEmpty()?null:options.getFirst());
    }
    private static String processingId(AtomizingRules.Selection option){
        return option.key();
    }
    public void cycleProcessing(){
        if(level==null || level.isClientSide() || !dev.ccd.CCDFeatures.enabled(getBlockState()))return;
        var fluid=tank.getPrimaryHandler().getFluid();
        var options=AtomizingRules.candidates(level,fluid);
        if(options.size()<2)return;
        var current=chooseProcessing(fluid);
        selectedProcessing=processingId(options.get((options.indexOf(current)+1)%options.size()));
        lookupRevision=-1;paidUntil=0;stopMist();setChanged();sendData();
    }

    public FluidAtomizerBlockEntity(BlockPos pos, BlockState state) {
        super(CopperDynamics.FLUID_ATOMIZER_BE.get(), pos, state);
        airCurrent = new MistAirCurrent(this);
    }
    @Override public Direction getAirFlowDirection() {
        return getSpeed()==0 ? null : getAirflowOriginSide();
    }
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(tank = SmartFluidTankBehaviour.single(this, CAPACITY));
    }
    @Override public void initialize() {
        super.initialize();
        FluidAtomizerBlock.updateSignal(level, worldPosition);
    }
    public boolean isFluidSide(Direction side) { return side == null || side.getAxis() != getBlockState().getValue(FluidAtomizerBlock.FACING).getAxis(); }
    private final IFluidHandler externalPort=new dev.ccd.logistics.LiveFluidPort(this,()->tank.getCapability());
    public IFluidHandler fluidHandler(Direction side) { return isFluidSide(side) ? externalPort : null; }
    public boolean mistActive() { return mistActive; }
    public FluidStack displayFluid() { return tank.getPrimaryHandler().getFluid().copy(); }
    public boolean hasDiffuser(){
        var facing=getAirflowOriginSide();
        return level!=null&&level.hasChunkAt(worldPosition.relative(facing))
            &&level.getBlockState(worldPosition.relative(facing)).getBlock() instanceof AtomizerDiffuserBlock
            &&level.getBlockState(worldPosition.relative(facing)).getValue(AtomizerDiffuserBlock.FACING)==facing;
    }
    private long diffuserPaidUntil;
    private FluidStack diffuserMedium=FluidStack.EMPTY;
    public boolean payDiffuserFluid(){
        var fluid=displayFluid();
        if(fluid.isEmpty())return false;
        if(FluidStack.isSameFluidSameComponents(fluid,diffuserMedium)&&level.getGameTime()<diffuserPaidUntil)return true;
        int base=fluid.has(DataComponents.POTION_CONTENTS)||fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get())
            ?dev.ccd.CCDConfig.ATOMIZER_POTION_COST.get():dev.ccd.CCDConfig.ATOMIZER_NORMAL_COST.get();
        int cost=consumptionAmount(base,fluid);
        if(fluid.getAmount()<cost)return false;
        tank.getPrimaryHandler().drain(cost,FluidAction.EXECUTE);
        diffuserMedium=fluid.copyWithAmount(1);diffuserPaidUntil=level.getGameTime()+20;
        return true;
    }
    public FluidStack activeFluid() { return activeFluid.copy(); }
    private FanProcessingType activeType() { return level != null && level.isClientSide() ? clientType : active == null ? null : active.type(); }
    public FanProcessingType nativeFallback() {
        if (active == null || active.recipe() == null || active.recipe().processingType().isEmpty()) return null;
        var type = AtomizingRules.parseType(active.recipe().processingType());
        return type == CopperDynamics.ATOMIZING_FAN_TYPE.get() ? null : type;
    }
    public AtomizingRecipe.ItemRule itemRule(ItemStack stack) {
        if (active != null && active.recipe() != null)
            for (var item : active.recipe().items()) if (item.input().test(stack)) return item;
        return null;
    }
    public String processingKey(ItemStack stack) {
        int index = active == null || active.recipe() == null ? -1 : active.recipe().items().indexOf(itemRule(stack));
        // Equivalent machines must share progress regardless of their setup history.
        return processingContext + ":" + index;
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        if (level != null && !level.isClientSide()) prepareMist();
        super.tick();
        if(level instanceof net.minecraft.server.level.ServerLevel server)fertilizeAirflow(server);
        if (level != null && level.isClientSide() && mistActive && level.getGameTime() % 5 == 0 && airCurrent.maxDistance > .25f) {
            Vec3 offset = Vec3.atLowerCornerOf(getAirflowOriginSide().getNormal());
            Vec3 pos = Vec3.atCenterOf(worldPosition).add(offset.scale(.7));
            level.addParticle(FluidFX.getFluidParticle(activeFluid), pos.x, pos.y, pos.z, offset.x * .08, offset.y * .08, offset.z * .08);
        }
    }
    private void prepareMist() {
        if(hasDiffuser()){stopMist();return;}
        if (getSpeed() == 0) { stopMist(); return; }
        if (activeRevision == AtomizingRules.revision() && active != null && active.recipe() != null && Math.abs(getSpeed()) < active.recipe().minimumRpm()) { stopMist(); return; }
        FluidStack available = tank.getPrimaryHandler().getFluid();
        // A paid interval owns its withdrawn medium; free mist still needs fluid in the tank.
        if (available.isEmpty() && !paidMist) { stopMist(); return; }
        if (mistActive && !available.isEmpty() && !FluidStack.isSameFluidSameComponents(available, activeFluid)) stopMist();
        if (mistActive && activeRevision == AtomizingRules.revision() && level.getGameTime() < paidUntil) return;
        if (lookupRevision != AtomizingRules.revision() || !FluidStack.isSameFluidSameComponents(available, lookupFluid)) {
            lookupFluid = available.copy();
            lookupRevision = AtomizingRules.revision();
            selected = chooseProcessing(available);
        }
        int consumption = selected == null ? 0 : consumptionAmount(selected.amount(),available);
        if (available.isEmpty() || selected == null || !selected.hasAction()
            || selected.recipe() != null && Math.abs(getSpeed()) < selected.recipe().minimumRpm()
            || available.getAmount() < consumption) { stopMist(); return; }
        FluidStack paid = consumption == 0 ? available.copyWithAmount(1)
            : tank.getPrimaryHandler().drain(consumption, FluidAction.EXECUTE);
        if (consumption > 0 && paid.getAmount() != consumption) { stopMist(); return; }
        boolean changed = !mistActive || active != selected || !FluidStack.isSameFluidSameComponents(activeFluid, paid);
        mistActive = true;
        paidMist = consumption > 0;
        active = selected;
        activeRevision = lookupRevision;
        activeFluid = paid;
        if (changed) processingContext = active.id() + ":" + activeRevision + ":"
            + BuiltInRegistries.FLUID.getKey(activeFluid.getFluid()) + ":" + activeFluid.getComponentsPatch();
        paidUntil = level.getGameTime() + selected.interval();
        if (changed) { nextEntityPulse = level.getGameTime(); updateAirFlow = true; sendData(); }
    }
    public static int consumptionAmount(int baseAmount) {
        return (int) Math.min(Integer.MAX_VALUE, Math.ceil(baseAmount * dev.ccd.CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER.get()));
    }
    private void fertilizeAirflow(net.minecraft.server.level.ServerLevel server){
        if(hasDiffuser()||!mistActive||!activeFluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get())
            ||airCurrent.bounds==null||airCurrent.maxDistance<=0){fertilizerExposure.clear();return;}
        var seen=new java.util.HashSet<BlockPos>();
        var bounds=airCurrent.bounds;
        for(var cursor:BlockPos.betweenClosed(BlockPos.containing(bounds.minX,bounds.minY,bounds.minZ),
            BlockPos.containing(Math.nextDown(bounds.maxX),Math.nextDown(bounds.maxY),Math.nextDown(bounds.maxZ)))){
            if(!server.hasChunkAt(cursor)||!FertilizerApplication.allowed(server.getBlockState(cursor)))continue;
            var pos=cursor.immutable();seen.add(pos);
            int ticks=fertilizerExposure.merge(pos,1,Integer::sum);
            if(ticks>=200){fertilizerExposure.put(pos,0);FertilizerApplication.apply(server,pos);}
        }
        fertilizerExposure.keySet().retainAll(seen);
    }
    public static int consumptionAmount(int baseAmount,FluidStack fluid) {
        if(!fluid.isEmpty()){
            var override=dev.ccd.CCDConfig.atomizerFluidOverride(fluid.getFluid());
            if(override.isPresent())return override.getAsInt();
        }
        double perFluid=fluid.isEmpty()?1:dev.ccd.CCDConfig.atomizerFluidMultiplier(fluid.getFluid());
        return (int)Math.min(Integer.MAX_VALUE,Math.ceil(baseAmount*dev.ccd.CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER.get()*perFluid));
    }
    private void stopMist() {
        boolean changed = mistActive;
        mistActive = false;
        paidMist = false;
        active = null;
        activeFluid = FluidStack.EMPTY;
        paidUntil = 0;
        if (changed) { updateAirFlow = true; sendData(); }
    }
    private void pulseEntities(List<net.minecraft.world.entity.Entity> entities) {
        if (level.isClientSide() || !mistActive || active == null || level.getGameTime() < nextEntityPulse) return;
        nextEntityPulse = level.getGameTime() + (active.recipe() == null ? 20 : active.recipe().entityInterval());
        for (var entity : entities) if (entity instanceof LivingEntity living && entity.isAlive() && dev.ccd.compat.SableAirflow.bounds(airCurrent,entity).intersects(airCurrent.bounds)) {
            var recipe = active.recipe();
            if (recipe != null && !recipe.entityTypes().isEmpty() && !recipe.entityTypes().contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) continue;
            AtomizerScripts.EntityResult scripted = null;
            if (recipe != null && !recipe.entityScript().isEmpty()) {
                scripted = AtomizerScripts.processEntity(recipe.entityScript(), new AtomizerScripts.EntityContext(
                    BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), entity.getUUID(), living.getHealth(), activeFluid,
                    getSpeed(), worldPosition, level.dimension().location()));
                if (scripted == null) continue;
            }
            dev.ccd.compat.FluidWorldEffects.applyMist(living,activeFluid.getFluidType());
            if (active.potion()) for (var effect : activeFluid.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
                applyEffect(living, mistPotionEffect(effect), 1);
            }
            if (recipe != null) {
                for (var effect : recipe.effects()) applyEffect(living, effect, .5);
                if (recipe.damage() > 0) living.hurt(level.damageSources().magic(), recipe.damage());
            }
            if (scripted != null) {
                for (var effect : scripted.effects()) applyEffect(living, effect, .5);
                if (scripted.damage() > 0) living.hurt(level.damageSources().magic(), scripted.damage());
            }
        }
    }
    /** Area application deliberately excludes fan item processing while retaining medium contact effects. */
    public void applyIrrigatorContact(LivingEntity target,FluidStack fluid){
        if(level==null||level.isClientSide()||fluid.isEmpty()||!target.isAlive()||target.isSpectator()
            ||target instanceof net.minecraft.world.entity.player.Player player&&player.isCreative())return;
        dev.ccd.compat.FluidWorldEffects.applyMist(target,fluid.getFluidType());
        var selection=chooseProcessing(fluid);
        if((selection==null||selection.type()==null)&&dev.ccd.CCDFluids.isPowderSnow(fluid.getFluid())){
            // Powder snow remains useful without an optional freezing fan addon. Do not fake
            // submersion or powder-snow collision; retain vanilla freezing immunity and damage tags.
            String key="CCDIrrigatorPowderSnow";var data=target.getPersistentData();long now=level.getGameTime();
            if(!data.contains(key)||data.getLong(key)!=now){
                data.putLong(key,now);target.clearFire();
                if(target.canFreeze()){
                    target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze(),target.getTicksFrozen()+3));
                    String damage=key+"/damage";
                    if(target.isFullyFrozen()&&(!data.contains(damage)||now-data.getLong(damage)>=40)){
                        data.putLong(damage,now);
                        target.hurt(target.damageSources().freeze(),target.getType().is(net.minecraft.tags.EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES)?5:1);
                    }
                }
            }
        }
        if(selection!=null&&selection.type()!=null&&target.isAlive()&&!target.isSpectator()
            &&!(target instanceof net.minecraft.world.entity.player.Player player&&player.isCreative())){
            // getTypeAt stays null with an irrigator: invoke only the native entity callback,
            // never the item/transported-stack processing path. Addons retain their own reactions.
            var type=selection.type();
            String key="CCDIrrigatorNativeContact/"+CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(type);
            var data=target.getPersistentData();long now=level.getGameTime();
            if(!data.contains(key)||data.getLong(key)!=now){
                data.putLong(key,now);
                AtomizerProcessing.withSource(this,()->type.affectEntity(target,level));
            }
        }
        if(selection==null||selection.recipe()==null)return;
        var recipe=selection.recipe();
        if(!recipe.entityTypes().isEmpty()&&!recipe.entityTypes().contains(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType())))return;
        String stamp="CCDIrrigatorContact";var data=target.getPersistentData();long now=level.getGameTime();
        if(data.contains(stamp)&&now-data.getLong(stamp)<recipe.entityInterval())return;
        data.putLong(stamp,now);
        for(var effect:recipe.effects())applyEffect(target,effect,.5);
        if(recipe.damage()>0)target.hurt(level.damageSources().magic(),recipe.damage());
        if(!recipe.entityScript().isEmpty()){
            var result=AtomizerScripts.processEntity(recipe.entityScript(),new AtomizerScripts.EntityContext(
                BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()),target.getUUID(),target.getHealth(),fluid,getSpeed(),worldPosition,level.dimension().location()));
            if(result!=null){for(var effect:result.effects())applyEffect(target,effect,.5);if(result.damage()>0)target.hurt(level.damageSources().magic(),result.damage());}
        }
    }
    public static MobEffectInstance mistPotionEffect(MobEffectInstance effect){
        int duration=effect.isInfiniteDuration()?600:Math.max(1,Math.min(600,effect.getDuration()/4));
        return new MobEffectInstance(effect.getEffect(),duration,Math.min(255,effect.getAmplifier()+1),effect.isAmbient(),effect.isVisible(),effect.showIcon());
    }
    private void applyEffect(LivingEntity target, MobEffectInstance effect, double strength) {
        if (effect.getEffect().value().isInstantenous()) effect.getEffect().value().applyInstantenousEffect(null, null, target, effect.getAmplifier(), strength);
        else target.addEffect(new MobEffectInstance(effect));
    }
    @Override public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("MistActive", mistActive);
        tag.putString("SelectedProcessing",selectedProcessing);
        tag.put("MistFluid", activeFluid.saveOptional(registries));
        var type = activeType();
        var id = type == null ? null : CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(type);
        tag.putString("MistType", id == null ? "" : id.toString());
    }
    @Override protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        selectedProcessing=tag.getString("SelectedProcessing");
        mistActive = clientPacket && tag.getBoolean("MistActive");
        paidMist = false;
        activeFluid = mistActive ? FluidStack.parseOptional(registries, tag.getCompound("MistFluid")) : FluidStack.EMPTY;
        clientType = tag.getString("MistType").isEmpty() ? null : FanProcessingType.parse(tag.getString("MistType"));
        if (clientPacket) airCurrent.rebuild();
        else { active = null; selected = null; paidUntil = 0; lookupRevision = -1; }
    }
    @Override public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        CCDTooltip.containerContents(tooltip, sneaking, tank.getCapability());
        CCDTooltip.heading(tooltip, "ccd.gui.goggles.atomizer");
        CCDTooltip.line(tooltip, mistActive ? ChatFormatting.AQUA : ChatFormatting.GRAY,
            mistActive ? "ccd.atomizer.active" : "ccd.atomizer.idle");
        var fluid=tank.getPrimaryHandler().getFluid();
        var current=level==null?null:chooseProcessing(fluid);
        if(!fluid.isEmpty()) {
            var description=hasDiffuser()||current==null||current.type()==null
                ?dev.ccd.compat.ProcessingNames.describeFluid(fluid):dev.ccd.compat.ProcessingNames.describe(current);
            CCDTooltip.stat(tooltip,"ccd.atomizer.processing",description.copy().withStyle(ChatFormatting.AQUA));
        }
        return true;
    }
    private static final class MistAirCurrent extends AirCurrent {
        private final FluidAtomizerBlockEntity owner;
        private MistAirCurrent(FluidAtomizerBlockEntity owner) { super(owner); this.owner = owner; }
          @Override public FanProcessingType getTypeAt(float offset) {
              if(owner.hasDiffuser())return null;
            var nativeType = super.getTypeAt(offset);
            return nativeType != null ? nativeType : owner.mistActive && offset >= 0 && offset <= maxDistance ? owner.activeType() : null;
        }
        @Override protected void tickAffectedEntities(Level world) {
            AtomizerProcessing.withSource(owner, () -> super.tickAffectedEntities(world));
            owner.pulseEntities(caughtEntities);
        }
        @Override public void tickAffectedHandlers() {
            AtomizerProcessing.withSource(owner, () -> super.tickAffectedHandlers());
        }
    }
}
