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
        refreshStructure();
    }
    @Override public void notifyMultiUpdated() {
        if(level==null || level.isClientSide()) return;
        var root=getControllerBE();
        if(root instanceof HorizontalSmartTankBlockEntity horizontal && root!=this){
            refreshMember(horizontal);return;
        }
        refreshStructure();
    }
    private void refreshStructure(){
        for(int length=0;length<height;length++)for(int x=0;x<width;x++)for(int z=0;z<width;z++){
            var memberPos=worldPosition.offset(structureOffset(x,length,z));
            if(!level.hasChunkAt(memberPos))continue;
            if(level.getBlockEntity(memberPos) instanceof HorizontalSmartTankBlockEntity member
                && member.getController().equals(worldPosition))member.refreshMember(this);
        }
    }
    private void refreshMember(HorizontalSmartTankBlockEntity root){
        window=root.window;windowStyle=root.windowStyle;
        cachedStorage=null;invalidateCapabilities();invalidateRenderBoundingBox();
        queueFluidStateUpdate();
        var delta=worldPosition.subtract(root.worldPosition);
        var axis=getMainConnectionAxis();
        int along=axis.choose(delta.getX(),delta.getY(),delta.getZ());
        int across=axis==Direction.Axis.X?delta.getZ():delta.getX();
        var visibleStyle=windowStyle.available(root.width,root.height)?windowStyle:HorizontalTankWindows.Style.WIDE;
        var panel=HorizontalTankWindows.panel(visibleStyle,window,root.width,root.height,delta.getY(),along,across);
        var next=getBlockState()
            .setValue(HorizontalSmartTankBlock.NEGATIVE_END,along==0)
            .setValue(HorizontalSmartTankBlock.POSITIVE_END,along==root.height-1)
            // Inherited native properties are inert compatibility with FluidTankBlock;
            // only PANEL and the two explicit ends select horizontal geometry.
            .setValue(HorizontalSmartTankBlock.SHAPE,com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.PLAIN)
            .setValue(HorizontalSmartTankBlock.PANEL,panel);
        if(!next.equals(getBlockState()))level.setBlock(worldPosition,next,6);
        sendData();setChanged();
    }
    @Override protected void refreshFluidState(net.neoforged.neoforge.fluids.FluidStack brightest){
        // Native FluidTankBlockEntity traverses a Y-axis structure. Keep its
        // brightness attenuation, but visit this tank's actual horizontal bounds.
        int light=(int)(brightest.getFluidType().getLightLevel(brightest)/1.2f);
        int filledLayers=(int)(getFillState()*width+1);
        boolean rises=brightest.getFluidType().isLighterThanAir();
        for(int along=0;along<height;along++)for(int vertical=0;vertical<width;vertical++)for(int across=0;across<width;across++){
            var pos=worldPosition.offset(structureOffset(vertical,along,across));
            if(!level.hasChunkAt(pos))continue;
            if(!(level.getBlockEntity(pos) instanceof HorizontalSmartTankBlockEntity member)
                ||!member.getController().equals(worldPosition))continue;
            int layer=pos.getY()-worldPosition.getY();
            boolean filled=rises?width-layer<=filledLayers:layer<filledLayers;
            int expected=filled?light:light>0?1:0;
            level.updateNeighbourForOutputSignal(pos,member.getBlockState().getBlock());
            if(member.luminosity!=expected)member.setLuminosity(expected);
        }
        setChanged();sendData();
    }
    @Override protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(getMainConnectionAxis()==Direction.Axis.X?height-1:width-1,width-1,getMainConnectionAxis()==Direction.Axis.Z?height-1:width-1);
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
    }
}
