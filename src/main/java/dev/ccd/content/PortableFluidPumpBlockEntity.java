package dev.ccd.content;

import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;

/** Pump with a short-lived hand-crank source on its existing shaft network. */
public final class PortableFluidPumpBlockEntity extends PortablePumpBaseBlockEntity {
    private int manualTicks;
    private boolean backwards;
    public PortableFluidPumpBlockEntity(BlockPos pos,BlockState state) { super(CopperDynamics.PORTABLE_PUMP_BE.get(),pos,state); }
    @Override public float pumpingSpeed() { return getSpeed(); }
    @Override public int targetFlow() {
        int flow=super.targetFlow();
        boolean handDriven=!hasSource();
        return handDriven?Math.min(MAX_FLOW,flow*4):flow;
    }
    @Override public boolean isPullingOnSide(boolean front) {
        return super.isPullingOnSide(front)^(pumpingSpeed()<0);
    }
    @Override public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        updateFlowIndicator();
        // Native pump skips reversals when the absolute RPM is unchanged.
        if(level!=null&&!level.isClientSide()&&previousSpeed!=getSpeed()
            &&Math.abs(previousSpeed)==Math.abs(getSpeed()))updatePressureChange();
    }
    private void updateFlowIndicator(){
        if(level==null||level.isClientSide()||getSpeed()==0)return;
        var state=level.getBlockState(worldPosition);
        if(!(state.getBlock() instanceof PortablePumpBaseBlock))return;
        boolean reversed=getSpeed()<0;
        if(state.getValue(PortablePumpBaseBlock.REVERSED)!=reversed){
            level.setBlockAndUpdate(worldPosition,state.setValue(PortablePumpBaseBlock.REVERSED,reversed));
            refreshBlockState();
        }
    }
    @Override protected double strokePhaseStep() {
        // The old 256 RPM cadence is the new low-speed baseline. Compress the
        // upper range to keep complete strokes readable rather than aliasing.
        double cyclesPerSecond=Math.min(3,Math.max(256/(120*Math.PI),
            256/(120*Math.PI)*Math.sqrt(Math.abs(pumpingSpeed())/4.0)));
        return cyclesPerSecond*Math.PI*2/20;
    }
    @Override public float getGeneratedSpeed() { return manualTicks>0?(backwards?-32:32):0; }
    public void updateHandRotation() {
        if(level==null||level.isClientSide())return;
        float old=getTheoreticalSpeed(),generated=getGeneratedSpeed();
        // External drives keep control; do not fight an existing source by hand.
        if(hasSource()) {
            var network=getOrCreateNetwork();
            if(network!=null){
                network.updateCapacityFor(this,generated==0?0:calculateAddedStressCapacity());
                network.updateStress();
            }
            sendData();return;
        }
        if(old!=generated) {
            detachKinetics();setSpeed(generated);
            setNetwork(generated==0?null:Long.valueOf(worldPosition.asLong()));
            if(generated!=0)attachKinetics();
            onSpeedChanged(old);
        }
        if(hasNetwork()) {
            var network=getOrCreateNetwork();
            network.updateCapacityFor(this,generated==0?0:calculateAddedStressCapacity());
            network.updateStressFor(this,calculateStressApplied());network.updateStress();
        }
        sendData();
    }
    public void turn(boolean reverse) {
        boolean changed=manualTicks==0||backwards!=reverse;
        manualTicks=10;backwards=reverse;
        updateHandRotation();
        if(changed)updatePressureChange();
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
        updateFlowIndicator();
        if(manualTicks>0&&--manualTicks==0&&level!=null&&!level.isClientSide()) { updateHandRotation();updatePressureChange(); }
    }
    @Override protected void write(CompoundTag tag,HolderLookup.Provider registries,boolean packet) {
        super.write(tag,registries,packet);
        // Like the native hand crank, persist the remaining source lifetime as
        // well as its direction; the parent also persists its kinetic speed.
        tag.putInt("ManualTicks",manualTicks);tag.putBoolean("ManualBackwards",backwards);
    }
    @Override protected void read(CompoundTag tag,HolderLookup.Provider registries,boolean packet) {
        manualTicks=Math.clamp(tag.getInt("ManualTicks"),0,10);backwards=tag.getBoolean("ManualBackwards");
        super.read(tag,registries,packet);
    }
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> tooltip,boolean sneaking) {
        super.addToGoggleTooltip(tooltip,sneaking);
        return true;
    }
}
