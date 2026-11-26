package dev.ccd.content;

import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Native horizontal connectivity with the existing controller-owned multi-fluid storage. */
public final class HorizontalSmartTankBlockEntity extends SmartFluidTankBlockEntity {
    private HorizontalTankWindows.Style windowStyle=HorizontalTankWindows.Style.WIDE;
    public HorizontalTankWindows.Style windowStyle(){return windowStyle;}
    @Override public void removeController(boolean keepContents){
        super.removeController(keepContents);
        if(level!=null && !level.isClientSide() && !isRemoved())notifyMultiUpdated();
    }
    @Override public void toggleWindows(){
        var root=getControllerBE();
        if(root!=this){if(root!=null)root.toggleWindows();return;}
        if(!window){windowStyle=HorizontalTankWindows.Style.WIDE;setWindows(true);return;}
        var styles=HorizontalTankWindows.Style.values();
        for(int next=windowStyle.ordinal()+1;next<styles.length;next++)if(styles[next].available(width,height)){
            windowStyle=styles[next];setWindows(true);return;
        }
        setWindows(false);
    }
    @Override public void write(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries,boolean clientPacket){
        super.write(tag,registries,clientPacket);tag.putString("WindowStyle",windowStyle.getSerializedName());
    }
    @Override protected void read(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries,boolean clientPacket){
        super.read(tag,registries,clientPacket);
        windowStyle=HorizontalTankWindows.Style.WIDE;
        for(var style:HorizontalTankWindows.Style.values())if(style.getSerializedName().equals(tag.getString("WindowStyle")))windowStyle=style;
    }
    public record WindowSettings(boolean open,HorizontalTankWindows.Style style) {}
    @Override public Object getExtraData(){return new WindowSettings(window,windowStyle);}
    @Override public void setExtraData(Object value){
        if(value instanceof WindowSettings settings){window=settings.open();windowStyle=settings.style();}
        else super.setExtraData(value);
    }
    @Override public Object modifyExtraData(Object value){
        if(value instanceof WindowSettings settings)return settings.open()?settings:getExtraData();
        return getExtraData();
    }
    public HorizontalSmartTankBlockEntity(BlockPos pos,BlockState state) { super(CopperDynamics.HORIZONTAL_SMART_TANK_BE.get(),pos,state); }
    @Override public Direction.Axis getMainConnectionAxis() { return getBlockState().getValue(HorizontalSmartTankBlock.AXIS); }
    @Override public int getMaxLength(Direction.Axis axis,int width) { return axis==getMainConnectionAxis()?getMaxHeight():getMaxWidth(); }
    @Override public int getMaxWidth() { return 3; }
    @Override public BlockPos structureOffset(int x,int y,int z) { return getMainConnectionAxis()==Direction.Axis.X?new BlockPos(y,x,z):new BlockPos(x,z,y); }
    @Override public void setWindows(boolean enabled) {
        if(level==null || level.isClientSide()) return;
        var root=getControllerBE();
        if(root!=null && root!=this){root.setWindows(enabled);return;}
        window=enabled;
        var parts=new java.util.ArrayList<HorizontalSmartTankBlockEntity>();
        for(int y=0;y<height;y++) for(int x=0;x<width;x++) for(int z=0;z<width;z++) {
            var pos=getController().offset(structureOffset(x,y,z));
            if(!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof HorizontalSmartTankBlockEntity part)
                || !getController().equals(part.getController())) continue;
            part.window=enabled;
            part.windowStyle=windowStyle;
            parts.add(part);
        }
        for(var part:parts)part.notifyMultiUpdated();
    }
    @Override public void notifyMultiUpdated() {
        cachedStorage=null; invalidateCapabilities(); invalidateRenderBoundingBox();
        if(level==null || level.isClientSide()) return;
        var root=getControllerBE();
        int width=root==null?this.width:root.getWidth();
        int height=root==null?this.height:root.getHeight();
        if(root!=null){window=root.hasWindow();if(root instanceof HorizontalSmartTankBlockEntity horizontal)windowStyle=horizontal.windowStyle;}
        if(!windowStyle.available(width,height))windowStyle=HorizontalTankWindows.Style.WIDE;
        int coordinate=getMainConnectionAxis().choose(worldPosition.getX(),worldPosition.getY(),worldPosition.getZ());
        int start=getMainConnectionAxis().choose(getController().getX(),getController().getY(),getController().getZ());
        // Shape quadrants are expressed in the upright model's local X/Z plane.
        // The blockstate rotates that plane onto the horizontal cross-section.
        var delta=worldPosition.subtract(getController());
        int localX=getMainConnectionAxis()==Direction.Axis.X?delta.getZ():delta.getX();
        int localZ=delta.getY();
        int along=coordinate-start;
        var panel=HorizontalTankWindows.panel(windowStyle,window,width,height,localZ,along,localX);
        var shape=com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.PLAIN;
        if(window) {
            if(width==1) shape=com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.WINDOW;
            else if(width==2){
                if(localX==0 && localZ==0) shape=com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.WINDOW_NW;
                else if(localX==1 && localZ==0) shape=com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.WINDOW_NE;
                else if(localX==0 && localZ==1) shape=com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.WINDOW_SW;
                else if(localX==1 && localZ==1) shape=com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.WINDOW_SE;
            }else if(width==3 && Math.abs(localX-localZ)==1)
                shape=com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.WINDOW;
        }
        // X90 maps local +Y to world -Z; X90/Y90 maps it to world +X.
        boolean reversed=getMainConnectionAxis()==Direction.Axis.Z;
        level.setBlock(worldPosition,getBlockState().setValue(HorizontalSmartTankBlock.BOTTOM,coordinate==(reversed?start+height-1:start))
            .setValue(HorizontalSmartTankBlock.TOP,coordinate==(reversed?start:start+height-1)).setValue(HorizontalSmartTankBlock.SHAPE,shape)
            .setValue(HorizontalSmartTankBlock.PANEL,panel),6);
        sendData(); setChanged();
        // Native tank connectivity notifies the controller after assigning the new
        // dimensions. Refresh every member so the previous end loses its cap and
        // the newly added end receives one, even when members were notified early.
        if(isController()){
            for(int length=0;length<height;length++)for(int x=0;x<width;x++)for(int z=0;z<width;z++){
                var memberPos=worldPosition.offset(structureOffset(x,length,z));
                if(memberPos.equals(worldPosition)||!level.hasChunkAt(memberPos))continue;
                if(level.getBlockEntity(memberPos) instanceof HorizontalSmartTankBlockEntity member
                    && member.getController().equals(worldPosition))member.notifyMultiUpdated();
            }
        }
    }
    @Override protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(getMainConnectionAxis()==Direction.Axis.X?height-1:width-1,width-1,getMainConnectionAxis()==Direction.Axis.Z?height-1:width-1);
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
    }
}
