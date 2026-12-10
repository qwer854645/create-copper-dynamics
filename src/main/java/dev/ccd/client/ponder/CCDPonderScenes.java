package dev.ccd.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.packager.*;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.*;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Authored demonstrations: each operation is followed by its visible result. */
public final class CCDPonderScenes {
    private static void vaultLevel(CreateSceneBuilder s,BlockPos root,float ratio){
        s.world().modifyBlockEntity(root,FluidSourceVaultBlockEntity.class,be->{
            var tag=new net.minecraft.nbt.CompoundTag();
            var tank=new net.neoforged.neoforge.fluids.capability.templates.FluidTank(Integer.MAX_VALUE);
            tank.setFluid(new FluidStack(Fluids.WATER,Math.max(1,(int)(FluidSourceVaultBlockEntity.threshold()*ratio))));
            tag.put("Tank",tank.writeToNBT(be.getLevel().registryAccess(),new net.minecraft.nbt.CompoundTag()));
            tag.putBoolean("Infinite",ratio>=1);be.loadWithComponents(tag,be.getLevel().registryAccess());
        });
    }
    public static void infiniteVault(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"infinite_vault","Establishing a Bottomless Fluid Supply");
        var root=new BlockPos(3,1,2);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        var volume=u.select().fromTo(2,1,1,4,3,3);
        s.overlay().showOutline(PonderPalette.BLUE,"vault_space",volume,60);
        say(s,u,root,"The Infinite Fluid Vault takes up a 3x3x3 space");
        click(s,u,root,new ItemStack(block));
        for(var part:FluidSourceVaultBlock.volume(root)){
            var state=block.defaultBlockState().setValue(FluidSourceVaultBlock.X,part.getX()-root.getX()+1)
                .setValue(FluidSourceVaultBlock.Y,part.getY()-root.getY()).setValue(FluidSourceVaultBlock.Z,part.getZ()-root.getZ()+1);
            s.world().setBlock(part,state,false);
        }
        s.world().showSection(volume,Direction.DOWN);s.idle(20);
        for(var direction:java.util.List.of(Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST))
            s.overlay().showOutline(PonderPalette.GREEN,"port_"+direction,u.select().position(root.relative(direction)),70);
        say(s,u,root.west(),"Transfer fluids through the four ports along its base");
        clickFace(s,u,root.west(),Direction.WEST,new ItemStack(Items.WATER_BUCKET));
        for(int i=1;i<=5;i++){vaultLevel(s,root,i*.1f);s.idle(8);}
        say(s,u,root,"Fill it with an eligible fluid to unlock a bottomless supply");
        vaultLevel(s,root,.3f);
        say(s,u,root,"Before it is full, draining fluid lowers the stored amount");
        for(int i=4;i<=10;i++){vaultLevel(s,root,i*.1f);s.idle(8);}
        var pump=new BlockPos(1,1,2);var output=new BlockPos(0,1,2);
        place(s,u,pump,AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING,Direction.WEST));
        s.world().setKineticSpeed(u.select().position(pump),32);
        tank(s,u,output,0);
        for(int i=1;i<=4;i++){water(s,output,i*1000);vaultLevel(s,root,1);s.idle(12);}
        say(s,u,root,"Once full, Pumps can draw from it endlessly without depleting it");
        s.overlay().showControls(u.vector().blockSurface(root.west(),Direction.WEST),Pointing.DOWN,45).rightClick().withItem(new ItemStack(Items.WATER_BUCKET));
        say(s,u,root.west(),"R-Click a port with a container to take fluid out or put it in");
        s.overlay().showControls(u.vector().centerOf(root),Pointing.DOWN,45).rightClick().whileSneaking().withItem(AllItems.WRENCH.asStack());
        s.world().hideSection(volume,Direction.UP);s.idle(25);
        s.world().showSection(volume,Direction.DOWN);vaultLevel(s,root,1);
        say(s,u,root,"By default, picking up the vault keeps its fluid and bottomless state intact");s.markAsFinished();
    }
    public static void fluidBasin(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_basin","Processing Multiple Fluids in a Basin");
        var basin=new BlockPos(2,2,2);var mixer=basin.above(2);
        place(s,u,basin,CopperDynamics.FLUID_BASIN.get().defaultBlockState());
        say(s,u,basin,"Fluid Basins work with the same machines as regular Basins");
        for(var fluid:java.util.List.of(Fluids.WATER,net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),com.simibubi.create.AllFluids.HONEY.get())){
            s.world().modifyBlockEntity(basin,FluidBasinBlockEntity.class,be->be.inputTank.getCapability().fill(new FluidStack(fluid,1000),FluidAction.EXECUTE));s.idle(20);
        }
        say(s,u,basin,"Its input holds four separate 2000 mB fluid tanks");
        s.world().modifyBlockEntity(basin,FluidBasinBlockEntity.class,be->be.inputTank.getCapability().fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE));
        click(s,u,basin,new ItemStack(Items.WATER_BUCKET));
        say(s,u,basin,"Each fluid stays in its own tank without overflowing into empty ones");
        s.world().modifyBlockEntity(basin,FluidBasinBlockEntity.class,be->{
            be.inputTank.getCapability().drain(new FluidStack(Fluids.WATER,2000),FluidAction.EXECUTE);
            be.inputTank.getCapability().drain(new FluidStack(net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),2000),FluidAction.EXECUTE);
            be.inputTank.getCapability().drain(new FluidStack(com.simibubi.create.AllFluids.HONEY.get(),2000),FluidAction.EXECUTE);
            be.inputTank.getCapability().fill(new FluidStack(Fluids.WATER,250),FluidAction.EXECUTE);
            be.inputTank.getCapability().fill(new FluidStack(net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),250),FluidAction.EXECUTE);
            be.inputInventory.setStackInSlot(0,new ItemStack(Items.OAK_LEAVES));
        });
        place(s,u,basin.below(),AllBlocks.BLAZE_BURNER.getDefaultState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED));
        place(s,u,mixer,AllBlocks.MECHANICAL_MIXER.getDefaultState());s.world().setKineticSpeed(u.select().position(mixer),64);
        s.world().modifyBlockEntity(mixer,com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity.class,be->{be.running=true;be.runningTicks=0;});
        say(s,u,basin,"Mix water, milk and leaves over heat to brew Builders Tea");
        s.world().modifyBlockEntity(basin,FluidBasinBlockEntity.class,be->{
            var recipe=be.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("create","mixing/tea"));
            recipe.ifPresent(holder->com.simibubi.create.content.processing.basin.BasinRecipe.apply(be,holder.value()));
        });s.idle(40);
        say(s,u,basin,"Input and output each offer nine item slots and four fluid tanks");
        var pipe=basin.east();place(s,u,pipe,AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(com.simibubi.create.content.fluids.pump.PumpBlock.FACING,Direction.EAST));
        s.world().setKineticSpeed(u.select().position(pipe),32);
        var destination=basin.east(2);tank(s,u,destination,0);
        s.world().modifyBlockEntity(basin,FluidBasinBlockEntity.class,be->{
            var target=be.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,destination,Direction.WEST);
            if(target!=null)net.neoforged.neoforge.fluids.FluidUtil.tryFluidTransfer(target,be.getTanks().getSecond().getCapability(),500,true);
        });
        say(s,u,basin,"Extract finished fluids through pipes, just like a regular Basin");s.markAsFinished();
    }
    private static final BlockPos SOURCE=new BlockPos(1,1,2), MACHINE=new BlockPos(2,1,2), SINK=new BlockPos(3,1,2);
    private static CreateSceneBuilder start(SceneBuilder builder,String id,String title){
        var s=new CreateSceneBuilder(builder);s.title(id,title);s.configureBasePlate(0,0,5);s.showBasePlate();s.idle(10);return s;
    }
    private static void place(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,BlockState state){
        s.world().setBlock(p,state,false);s.world().showSection(u.select().position(p),Direction.DOWN);s.idle(8);
    }
    private static void say(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,String text){
        say(s,u,p,text,false);
    }
    private static void sayRed(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,String text){
        say(s,u,p,text,true);
    }
    private static void say(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,String text,boolean red){
        int duration=Math.max(65,Math.min(110,text.length()));
        s.addKeyframe();var caption=s.overlay().showText(duration).text(text).pointAt(u.vector().centerOf(p)).placeNearTarget();
        if(red)caption.colored(PonderPalette.RED);
        s.idle(duration+8);
    }
    private static void click(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,ItemStack item){
        s.overlay().showControls(u.vector().topOf(p),Pointing.DOWN,40).rightClick().withItem(item);
    }
    private static void clickFace(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,Direction face,ItemStack item){
        s.overlay().showControls(u.vector().blockSurface(p,face),Pointing.DOWN,40).rightClick().withItem(item);
    }
    private static void tank(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,int amount){
        place(s,u,p,AllBlocks.FLUID_TANK.getDefaultState());liquid(s,p,new FluidStack(Fluids.WATER,amount));
    }
    private static void liquid(CreateSceneBuilder s,BlockPos p,FluidStack fluid){
        s.world().modifyBlockEntity(p,net.minecraft.world.level.block.entity.BlockEntity.class,be->{
            var h=be.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,p,null);
            if(h!=null){h.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);if(!fluid.isEmpty())h.fill(fluid.copy(),FluidAction.EXECUTE);}
        });
    }
    private static void water(CreateSceneBuilder s,BlockPos p,int amount){liquid(s,p,new FluidStack(Fluids.WATER,amount));}
    private static void faucetFlow(CreateSceneBuilder s,BlockPos p,int distance){
        s.world().modifyBlockEntity(p,FaucetBlockEntity.class,be->{
            be.setBlockState(be.getLevel().getBlockState(p));
            var registries=be.getLevel().registryAccess();var tag=be.saveWithFullMetadata(registries);
            tag.put("FlowingFluid",new FluidStack(Fluids.WATER,1).saveOptional(registries));
            tag.putInt("FlowTicks",com.simibubi.create.content.fluids.spout.SpoutBlockEntity.FILLING_TIME);
            tag.putInt("FlowDistance",distance);
            // These animation fields are read only from client packets, not by modifyBlockEntityNBT's normal NBT load.
            be.readClient(tag,registries);
        });
    }
    private static void horizontalWindows(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos origin,int length,HorizontalTankWindows.Style style,boolean open){
        // Ponder is client-side: reproduce the synchronized NBT and member states instead of server-only setWindows.
        s.world().modifyBlockEntityNBT(u.select().fromTo(origin,origin.east(length-1)),HorizontalSmartTankBlockEntity.class,tag->{
            tag.putBoolean("Window",open);tag.putString("WindowStyle",style.getSerializedName());
        });
        for(int i=0;i<length;i++){
            var panel=HorizontalTankWindows.panel(style,open,1,length,0,i,0);
            s.world().modifyBlock(origin.east(i),state->state.setValue(HorizontalSmartTankBlock.PANEL,panel)
                .setValue(HorizontalSmartTankBlock.SHAPE,com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.PLAIN),false);
            s.world().modifyBlockEntity(origin.east(i),HorizontalSmartTankBlockEntity.class,be->be.setBlockState(be.getLevel().getBlockState(be.getBlockPos())));
        }
    }
    private static void signal(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,boolean on){
        signal(s,u,p,MACHINE,on);
    }
    private static void floorSignal(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,boolean on){
        place(s,u,p,Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR)
            .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        click(s,u,p,ItemStack.EMPTY);s.world().modifyBlock(p,state->state.setValue(BlockStateProperties.POWERED,on),true);s.idle(10);
    }
    private static void signal(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,BlockPos attached,boolean on){
        if(on){
            var face=p.getY()>attached.getY()?AttachFace.FLOOR:AttachFace.WALL;
            var facing=face==AttachFace.FLOOR?Direction.SOUTH:Direction.fromDelta(p.getX()-attached.getX(),0,p.getZ()-attached.getZ());
            place(s,u,p,Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,face)
                .setValue(BlockStateProperties.HORIZONTAL_FACING,facing).setValue(BlockStateProperties.POWERED,false));
        }
        click(s,u,p,ItemStack.EMPTY);
        s.world().modifyBlock(p,state->state.setValue(BlockStateProperties.POWERED,on),true);
        s.idle(10);
    }
    private static void route(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos a,BlockPos b){
        s.overlay().showOutline(PonderPalette.GREEN,"active_route",u.select().fromTo(a,b),55);
    }
    private static void depot(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,ItemStack item){
        place(s,u,p,AllBlocks.DEPOT.getDefaultState());s.world().createItemOnBeltLike(p,Direction.NORTH,item);
    }
    private static void convert(CreateSceneBuilder s,BlockPos p,ItemStack result){
        s.world().modifyBlockEntity(p,com.simibubi.create.content.logistics.depot.DepotBlockEntity.class,be->
            be.getBehaviour(com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TYPE)
            .handleProcessingOnAllItems(item->{var out=item.copy();out.stack=result.copy();return com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult.convertToAndLeaveHeld(java.util.List.of(out),null);}));
    }
    private static void drive(CreateSceneBuilder s,SceneBuildingUtil u,BlockPos p,float speed){
        s.world().setKineticSpeed(u.select().position(p),speed);
        s.world().modifyBlockEntity(p,FluidAtomizerBlockEntity.class,be->{
            var tag=be.saveWithFullMetadata(be.getLevel().registryAccess());
            tag.putBoolean("MistActive",true);tag.put("MistFluid",new FluidStack(Fluids.WATER,1).saveOptional(be.getLevel().registryAccess()));
            tag.putString("MistType","create:splashing");be.readClient(tag,be.getLevel().registryAccess());
        });
    }
    private static void armPoints(CreateSceneBuilder s,BlockPos arm,BlockPos input,BlockPos output){
        s.world().modifyBlockEntity(arm,FluidArmBlockEntity.class,be->{
            var world=be.getLevel();
            be.configure(java.util.List.of(
                new dev.ccd.logistics.FluidArmPoint(world,input,world.getBlockState(input),Direction.NORTH,com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.Mode.TAKE),
                new dev.ccd.logistics.FluidArmPoint(world,output,world.getBlockState(output),Direction.UP,com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.Mode.DEPOSIT)));
        });
    }
    private static void armMove(CreateSceneBuilder s,BlockPos arm,boolean output,ItemStack cargo){
        s.world().instructArm(arm,output?com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase.MOVE_TO_OUTPUT:com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase.MOVE_TO_INPUT,cargo,0);
        s.idle(40);
    }

    public static void tankBurner(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"tank_burner","Fueling Tank Blaze Burners");
        tank(s,u,SOURCE,0);liquid(s,SOURCE,new FluidStack(Fluids.LAVA,4000));
        place(s,u,MACHINE,AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING,Direction.EAST));s.world().setKineticSpeed(u.select().position(MACHINE),32);
        place(s,u,SINK,AllBlocks.BLAZE_BURNER.getDefaultState());
        say(s,u,SINK,"Blaze Burners cannot normally drink liquid fuel directly");
        s.world().setBlock(SINK,CopperDynamics.TANK_BURNER.get().defaultBlockState(),true);
        s.world().modifyBlockEntity(SINK,TankBlazeBurnerBlockEntity.class,be->be.tank.fill(new FluidStack(Fluids.LAVA,2000),FluidAction.EXECUTE));liquid(s,SOURCE,new FluidStack(Fluids.LAVA,2000));
        say(s,u,SINK,"Tank Blaze Burners burn liquid fuel stored in their base tank");
        s.world().modifyBlock(SINK,state->state.setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED),true);
        say(s,u,SINK,"Pump liquid fuel into the tank to keep the burner lit");
        click(s,u,SINK,new ItemStack(Items.COAL));say(s,u,SINK,"Solid fuel still works, and a Pipetting Arm can fill the tank too");s.markAsFinished();
    }
    public static void redstonePump(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"redstone_pump","Reversing Flow with Redstone");
        var lever=new BlockPos(2,1,3);
        tank(s,u,SOURCE,6000);tank(s,u,SINK,0);
        place(s,u,MACHINE,CopperDynamics.REDSTONE_FLUID_PUMP.get().defaultBlockState().setValue(RedstoneFluidPumpBlock.FACING,Direction.EAST));drive(s,u,MACHINE,32);
        say(s,u,MACHINE,"This Mechanical Pump uses Redstone to switch its pumping direction");
        route(s,u,SOURCE,SINK);water(s,SOURCE,3000);water(s,SINK,3000);
        say(s,u,MACHINE,"Without a signal, fluid flows toward the green mark on the dial");
        floorSignal(s,u,lever,true);s.world().modifyBlock(MACHINE,state->state.setValue(RedstoneFluidPumpBlock.POWERED,true),true);
        s.overlay().showOutline(PonderPalette.RED,"active_route",u.select().fromTo(SOURCE,SINK),55);
        water(s,SOURCE,6000);water(s,SINK,0);sayRed(s,u,MACHINE,"With a signal, it reverses toward the red mark instead");s.markAsFinished();
    }
    public static void portablePump(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"portable_pump","Pumping Fluids by Hand");tank(s,u,SOURCE,3000);tank(s,u,SINK,0);
        place(s,u,MACHINE,CopperDynamics.PORTABLE_PUMP.get().defaultBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));click(s,u,MACHINE,ItemStack.EMPTY);drive(s,u,MACHINE,32);
        say(s,u,MACHINE,"R-Click to give the pump a brief turn by hand");water(s,SOURCE,2000);water(s,SINK,1000);
        drive(s,u,MACHINE,-32);water(s,SOURCE,3000);water(s,SINK,0);say(s,u,MACHINE,"Sneak-click to drive it in the opposite direction");
        say(s,u,MACHINE,"Attach a Shaft whenever continuous pumping is needed");s.markAsFinished();
    }
    public static void buffering(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"buffered_delivery","Pumping from a Buffer");place(s,u,MACHINE,CopperDynamics.BUFFER_PUMP.get().defaultBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));tank(s,u,SINK,0);
        click(s,u,MACHINE,new ItemStack(Items.WATER_BUCKET));liquid(s,MACHINE,new FluidStack(Fluids.WATER,2000));say(s,u,MACHINE,"Fill the Buffer Pump by hand or through a Fluid Pipe");
        drive(s,u,MACHINE,32);liquid(s,MACHINE,new FluidStack(Fluids.WATER,1000));water(s,SINK,1000);say(s,u,SINK,"Supply rotation to push stored fluid out through the front");
        say(s,u,MACHINE,"It holds up to two buckets and does not pull from storage behind it");s.markAsFinished();
    }
    public static void creativeSupply(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"creative_supply","Creative Delivery Fluid Tanks");place(s,u,MACHINE,CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));tank(s,u,SINK,0);
        click(s,u,MACHINE,new ItemStack(Items.WATER_BUCKET));s.world().modifyBlockEntity(MACHINE,CreativeDeliveryTankBlockEntity.class,be->be.select(new FluidStack(Fluids.WATER,1000)));
        water(s,SINK,8000);say(s,u,MACHINE,"R-Click with a filled container to choose an endless fluid supply");
        s.world().modifyBlockEntity(MACHINE,CreativeDeliveryTankBlockEntity.class,be->be.worldOutput.setValue(1));say(s,u,MACHINE,"Use the side panel to choose between containers or spilling into the world");
        click(s,u,MACHINE,AllItems.WRENCH.asStack());say(s,u,MACHINE,"Use a Wrench to rotate the outlet where needed");s.markAsFinished();
    }
    public static void valves(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_switching","Switching Fluid Branches");place(s,u,MACHINE,CopperDynamics.THREE_WAY_VALVE.get().defaultBlockState().setValue(BlockStateProperties.FACING,Direction.WEST));
        for(var d:java.util.List.of(Direction.EAST,Direction.WEST,Direction.UP))place(s,u,MACHINE.relative(d),AllBlocks.FLUID_PIPE.get().getAxisState(d.getAxis()));
        s.overlay().showOutline(PonderPalette.BLUE,"common",u.select().position(MACHINE.east()),55);say(s,u,MACHINE.east(),"The silver mouth serves as the shared port for both branches");
        route(s,u,MACHINE.east(),MACHINE.west());say(s,u,MACHINE,"Without Redstone, fluid travels straight through to the opposite side");
        floorSignal(s,u,MACHINE.south(),true);s.world().modifyBlock(MACHINE,state->state.setValue(ThreeWayValveBlock.POWERED,true),true);
        s.overlay().showOutline(PonderPalette.RED,"active_route",u.select().fromTo(MACHINE,MACHINE.above()),55);
        sayRed(s,u,MACHINE.above(),"A Redstone Signal diverts the common port to the side branch");s.markAsFinished();
    }
    public static void redstoneValve(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"redstone_valving","Controlling Fluid Flow with Redstone Valves");
        s.world().setBlock(MACHINE,CopperDynamics.REDSTONE_FLUID_VALVE.get().defaultBlockState()
            .setValue(BlockStateProperties.FACING,Direction.UP)
            .setValue(com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE,false),false);
        for(var d:java.util.List.of(Direction.NORTH,Direction.SOUTH))s.world().setBlock(MACHINE.relative(d),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.Z),false);
        // Pipe rim models must see the valve state, not air outside their section mask.
        s.world().showSection(u.select().fromTo(MACHINE.north(),MACHINE.south()),Direction.DOWN);s.idle(24);
        var lever=MACHINE.west();
        say(s,u,MACHINE,"Fluids pass freely while the valve is unpowered");floorSignal(s,u,lever,true);
        s.world().modifyBlock(MACHINE,state->state.setValue(RedstoneFluidValveBlock.POWERED,true).setValue(RedstoneFluidValveBlock.ENABLED,false),true);sayRed(s,u,MACHINE,"Powering the valve closes the fluid connection");
        click(s,u,lever,ItemStack.EMPTY);s.world().modifyBlock(lever,state->state.setValue(BlockStateProperties.POWERED,false),true);s.idle(10);
        s.world().modifyBlock(MACHINE,state->state.setValue(RedstoneFluidValveBlock.POWERED,false).setValue(RedstoneFluidValveBlock.ENABLED,true),true);say(s,u,MACHINE,"Remove the signal to open it again; a Pump is still needed to move fluid");s.markAsFinished();
    }
    public static void omniPumping(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"omni_pumping","Configuring an Omnidirectional Pump");place(s,u,MACHINE,CopperDynamics.OMNI_PUMP.get().defaultBlockState());click(s,u,MACHINE,AllItems.WRENCH.asStack());
        say(s,u,MACHINE,"R-Click any face with a Wrench to assign its role");
        s.world().modifyBlock(MACHINE,state->state.setValue(OmniPumpBlock.PORTS.get(Direction.WEST),OmniPumpBlock.INPUT).setValue(OmniPumpBlock.PORTS.get(Direction.EAST),OmniPumpBlock.OUTPUT).setValue(OmniPumpBlock.PORTS.get(Direction.UP),OmniPumpBlock.SHAFT),true);
        tank(s,u,SOURCE,6000);tank(s,u,SINK,0);drive(s,u,MACHINE,32);route(s,u,SOURCE,SINK);
        say(s,u,MACHINE,"Power a Shaft port to move fluid from Inlets to Outlets");water(s,SOURCE,3000);water(s,SINK,3000);
        s.world().modifyBlock(MACHINE,state->state.setValue(OmniPumpBlock.PORTS.get(Direction.EAST),OmniPumpBlock.CLOSED),true);say(s,u,SINK,"Closing the Outlet stops the pump from drawing more fluid");s.markAsFinished();
    }
    public static void transfer(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_transfer","Direct Fluid Transfer");tank(s,u,SOURCE,4000);tank(s,u,SINK,0);
        place(s,u,MACHINE,CopperDynamics.FLUID_TRANSMITTER.get().defaultBlockState().setValue(FluidTransmitterBlock.FACING,Direction.EAST));
        say(s,u,MACHINE,"Point the transmitter from one container toward another");water(s,SOURCE,3000);water(s,SINK,1000);say(s,u,SINK,"Fluid Transmitters move fluid between containers without rotational power");
        signal(s,u,MACHINE.north(),true);s.world().modifyBlock(MACHINE,state->state.setValue(FluidTransmitterBlock.POWERED,true),true);sayRed(s,u,MACHINE,"A Redstone Signal pauses the transfer");s.markAsFinished();
    }
    public static void hatches(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_hatches","Accessing Fluids with Hatches");var source=MACHINE.south();tank(s,u,source,3000);
        place(s,u,MACHINE,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.SOUTH));
        clickFace(s,u,MACHINE,Direction.NORTH,new ItemStack(Items.BUCKET));say(s,u,MACHINE,"Fluid Hatches give access to storage behind them");water(s,source,2000);
        say(s,u,MACHINE,"R-Click the front with a container to insert or extract fluid");
        s.world().setBlock(MACHINE,CopperDynamics.SMART_FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.SOUTH),false);
        s.world().setFilterData(u.select().position(MACHINE),SmartFluidHatchBlockEntity.class,new ItemStack(Items.WATER_BUCKET));
        say(s,u,MACHINE,"Set a fluid or Fluid Filter on the Smart Hatch");clickFace(s,u,MACHINE,Direction.NORTH,new ItemStack(Items.BUCKET));water(s,source,1000);
        say(s,u,MACHINE,"Only matching fluids can pass through");s.markAsFinished();
    }
    public static void access(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_access","Extending Fluid Access");tank(s,u,SOURCE,4000);
        place(s,u,MACHINE,CopperDynamics.FLUID_ACCESS_PORT.get().defaultBlockState().setValue(FluidAccessBlock.FACING,Direction.EAST));
        place(s,u,MACHINE.south(),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.Z));
        say(s,u,MACHINE,"Attach the port to a container to expose extra fluid connections");route(s,u,SOURCE,MACHINE.south());say(s,u,MACHINE.south(),"The remaining faces reach the same stored fluid");
        signal(s,u,MACHINE.above(),true);s.world().modifyBlock(MACHINE,state->state.setValue(FluidAccessBlock.POWERED,true),true);sayRed(s,u,MACHINE,"Power a port with Redstone to disable it");s.markAsFinished();
    }
    public static void bridge(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_bridge","Bridging Two Containers");tank(s,u,SOURCE,4000);tank(s,u,SINK,0);liquid(s,SINK,new FluidStack(Fluids.LAVA,2000));
        place(s,u,MACHINE,CopperDynamics.FLUID_BRIDGE.get().defaultBlockState().setValue(FluidAccessBlock.FACING,Direction.EAST).setValue(FluidAccessBlock.ATTACHED_NEGATIVE,true).setValue(FluidAccessBlock.ATTACHED_POSITIVE,true));place(s,u,MACHINE.south(),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.Z));
        say(s,u,MACHINE,"A Fluid Bridge accesses two containers through one port");s.overlay().showFilterSlotInput(u.vector().blockSurface(MACHINE,Direction.WEST),Direction.WEST,50);
        s.world().modifyBlockEntity(MACHINE,FluidAccessBlockEntity.class,be->be.filters.get(Direction.WEST).setFilter(new ItemStack(Items.WATER_BUCKET)));
        say(s,u,MACHINE,"Each end can be given its own fluid filter");say(s,u,MACHINE,"Connect directly to containers; ports and bridges cannot be chained");s.markAsFinished();
    }
    public static void tanks(SceneBuilder b,SceneBuildingUtil u){storage(b,u,false);}
    public static void horizontalTanks(SceneBuilder b,SceneBuildingUtil u){storage(b,u,true);}
    private static void storage(SceneBuilder b,SceneBuildingUtil u,boolean horizontal){
        var s=start(b,horizontal?"horizontal_tanks":"smart_tanks",horizontal?"Building Horizontal Smart Tanks":"Storing Multiple Fluids in Smart Tanks");
        var block=horizontal?CopperDynamics.HORIZONTAL_SMART_TANK.get():CopperDynamics.SMART_FLUID_TANK.get();
        var origin=SOURCE;int length=3;
        for(int i=0;i<length;i++){
            var pos=horizontal?origin.east(i):origin.above(i);
            var state=block.defaultBlockState().setValue(com.simibubi.create.content.fluids.tank.FluidTankBlock.BOTTOM,i==0).setValue(com.simibubi.create.content.fluids.tank.FluidTankBlock.TOP,i==length-1);
            if(horizontal)state=state.setValue(HorizontalSmartTankBlock.AXIS,Direction.Axis.X)
                .setValue(HorizontalSmartTankBlock.SHAPE,com.simibubi.create.content.fluids.tank.FluidTankBlock.Shape.PLAIN);
            s.world().setBlock(pos,state,false);
            s.world().showSection(u.select().position(pos),Direction.DOWN);s.idle(3);
            s.world().modifyBlockEntity(pos,SmartFluidTankBlockEntity.class,be->{be.preventConnectivityUpdate();be.setController(origin);be.setWidth(1);be.setHeight(length);});
        }
        say(s,u,origin,horizontal?"Place them side by side to extend the tank horizontally":"Smart Tanks can be combined to expand their storage");
        s.world().modifyBlockEntity(origin,SmartFluidTankBlockEntity.class,be->{be.inventory.fill(new FluidStack(Fluids.WATER,4000),FluidAction.EXECUTE);be.inventory.fill(new FluidStack(Fluids.LAVA,2000),FluidAction.EXECUTE);});
        say(s,u,origin,"Different fluids share the total space without mixing");
        if(horizontal){
            for(var style:java.util.List.of(HorizontalTankWindows.Style.ENDS,HorizontalTankWindows.Style.THIRDS)){
                click(s,u,origin,AllItems.WRENCH.asStack());s.idle(7);horizontalWindows(s,u,origin,length,style,true);s.idle(40);
            }
            click(s,u,origin,AllItems.WRENCH.asStack());s.idle(7);horizontalWindows(s,u,origin,length,HorizontalTankWindows.Style.THIRDS,false);
        }else{
            click(s,u,origin,AllItems.WRENCH.asStack());s.idle(7);
            s.world().modifyBlockEntity(origin,SmartFluidTankBlockEntity.class,be->be.setWindows(false));
        }
        say(s,u,origin,"Use a Wrench to toggle the viewing windows");s.markAsFinished();
    }
    private static void faucetState(CreateSceneBuilder s,BlockPos faucet,boolean open,boolean powered){
        s.world().modifyBlock(faucet,state->state.setValue(FaucetBlock.OPEN,open).setValue(FaucetBlock.POWERED,powered),false);
        s.world().modifyBlockEntity(faucet,FaucetBlockEntity.class,be->be.setBlockState(be.getLevel().getBlockState(faucet)));
    }
    public static void faucets(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_faucets","Pouring and Filling with Faucets");
        var source=new BlockPos(1,3,3);var faucet=source.north();var cauldron=faucet.below();
        int fillingTime=com.simibubi.create.content.fluids.spout.SpoutBlockEntity.FILLING_TIME;
        int perLevel=com.simibubi.create.api.behaviour.spouting.CauldronSpoutingBehavior.CAULDRON_INFO.get(Fluids.WATER).amount();
        tank(s,u,source,4000);
        place(s,u,faucet,CopperDynamics.FAUCET.get().defaultBlockState().setValue(FaucetBlock.FACING,Direction.NORTH));
        place(s,u,cauldron,Blocks.CAULDRON.defaultBlockState());
        click(s,u,faucet,ItemStack.EMPTY);s.idle(7);faucetState(s,faucet,true,false);
        faucetFlow(s,faucet,1);s.idle(fillingTime);
        s.world().setBlock(cauldron,Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL,1),false);
        water(s,source,4000-perLevel);
        say(s,u,faucet,"Open a Faucet to pour fluid from behind into the container below");
        click(s,u,faucet,ItemStack.EMPTY);s.idle(7);faucetState(s,faucet,false,false);
        say(s,u,faucet,"R-Click to open or close it by hand");
        click(s,u,faucet,ItemStack.EMPTY);s.idle(7);faucetState(s,faucet,true,false);
        faucetFlow(s,faucet,1);s.idle(fillingTime);
        s.world().setBlock(cauldron,Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL,2),false);
        water(s,source,4000-2*perLevel);

        var smartSource=new BlockPos(3,3,3);var smart=smartSource.north();var items=smart.below(2);
        var waterBottle=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.WATER);
        tank(s,u,smartSource,4000);
        place(s,u,smart,CopperDynamics.SMART_FAUCET.get().defaultBlockState().setValue(FaucetBlock.FACING,Direction.NORTH));
        click(s,u,smart,ItemStack.EMPTY);s.idle(7);faucetState(s,smart,true,false);
        say(s,u,smart,"The Smart Faucet uses the same handle and rear supply");
        depot(s,u,items,new ItemStack(Items.GLASS_BOTTLE));
        s.overlay().showOutline(PonderPalette.BLUE,"faucet_filling_distance",u.select().fromTo(smart.below(),items),90);
        say(s,u,smart,"Place it one or two blocks above a Depot or Belt to fill items");
        s.overlay().showFilterSlotInput(u.vector().blockSurface(smart,Direction.NORTH),Direction.NORTH,65);
        say(s,u,smart,"Hold R-Click on the filter slot to pick Fluid Filter or Output Filter");
        clickFace(s,u,smart,Direction.NORTH,new ItemStack(Items.WATER_BUCKET));
        s.world().setFilterData(u.select().position(smart),SmartFaucetBlockEntity.class,new ItemStack(Items.WATER_BUCKET));
        say(s,u,smart,"Fluid Filter mode chooses which fluid is poured or used for filling");
        faucetFlow(s,smart,2);s.idle(fillingTime);convert(s,items,waterBottle);water(s,smartSource,3750);
        say(s,u,items,"Matching items below are filled automatically");
        s.world().modifyBlockEntity(smart,SmartFaucetBlockEntity.class,be->be.setOutputMode(true));
        clickFace(s,u,smart,Direction.NORTH,waterBottle);
        s.world().setFilterData(u.select().position(smart),SmartFaucetBlockEntity.class,waterBottle);
        say(s,u,smart,"Output Filter mode only crafts matching items and will not pour into containers");

        // Introduce the Redstone controls only after both Faucets' normal operations.
        var casing=new BlockPos(2,2,2);var lever=casing.above();
        click(s,u,items,new ItemStack(Items.GLASS_BOTTLE));convert(s,items,new ItemStack(Items.GLASS_BOTTLE));s.idle(10);
        place(s,u,casing,AllBlocks.COPPER_CASING.getDefaultState());
        place(s,u,lever,Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR)
            .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        click(s,u,lever,ItemStack.EMPTY);
        s.world().modifyBlock(lever,state->state.setValue(BlockStateProperties.POWERED,true),false);
        faucetState(s,faucet,true,true);faucetState(s,smart,true,true);
        sayRed(s,u,lever,"A Redstone Signal pauses pouring and filling on both Faucets");
        click(s,u,lever,ItemStack.EMPTY);
        s.world().modifyBlock(lever,state->state.setValue(BlockStateProperties.POWERED,false),false);
        faucetState(s,faucet,true,false);faucetState(s,smart,true,false);
        faucetFlow(s,faucet,1);faucetFlow(s,smart,2);s.idle(fillingTime);
        s.world().setBlock(cauldron,Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL,3),false);
        water(s,source,4000-3*perLevel);convert(s,items,waterBottle);water(s,smartSource,3500);
        say(s,u,lever,"Removing the signal resumes flow while leaving the handle open");s.markAsFinished();
    }
    public static void collection(SceneBuilder b,SceneBuildingUtil u){collect(b,u,false);}
    public static void smartCollection(SceneBuilder b,SceneBuildingUtil u){collect(b,u,true);}
    private static void collect(SceneBuilder b,SceneBuildingUtil u,boolean smart){
        var s=start(b,smart?"smart_collection":"fluid_collection",smart?"Filtering Collected Fluid":"Collecting Fluids from Above");tank(s,u,MACHINE,0);var grate=MACHINE.above();place(s,u,grate,(smart?CopperDynamics.SMART_COLLECTION_GRATE.get():CopperDynamics.COPPER_COLLECTION_GRATE.get()).defaultBlockState());place(s,u,grate.above(),Blocks.WATER.defaultBlockState());
        say(s,u,grate,"Copper Collection Grates collect fluid touching their top face");s.world().setBlock(grate.above(),Blocks.AIR.defaultBlockState(),true);water(s,MACHINE,1000);
        if(smart){s.world().setFilterData(u.select().position(grate),SmartCollectionGrateBlockEntity.class,new ItemStack(Items.WATER_BUCKET));say(s,u,grate,"Use the filter slot on a Smart Grate to restrict what it collects");signal(s,u,grate.east(),grate,true);s.world().modifyBlock(grate,state->state.setValue(SmartCollectionGrateBlock.POWERED,true),true);sayRed(s,u,grate,"Power it with Redstone to pause collection");}
        s.markAsFinished();
    }
    public static void waterSupply(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"water_supply","Automatic Water Supply");place(s,u,MACHINE,CopperDynamics.COPPER_WATER_SUPPLY.get().defaultBlockState());tank(s,u,SINK,0);water(s,SINK,8000);say(s,u,MACHINE,"The Conduit Water Cage keeps adjacent containers filled with water");signal(s,u,MACHINE.north(),true);s.world().modifyBlock(MACHINE,state->state.setValue(CopperWaterSupplyBlock.POWERED,true),true);sayRed(s,u,MACHINE,"Power it with Redstone to pause automatic filling; pipes and buckets still work");s.markAsFinished();
    }
    public static void packaging(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_packaging","Packaging and Unpacking Fluids");tank(s,u,SOURCE,4000);place(s,u,MACHINE,CopperDynamics.FLUID_PACKAGER.get().defaultBlockState().setValue(PackagerBlock.FACING,Direction.EAST));
        s.overlay().showOutline(PonderPalette.BLUE,"packager_target",u.select().fromTo(SOURCE,MACHINE),55);
        say(s,u,MACHINE,"Attach a Fluid Packager to a fluid container or processing machine");
        signal(s,u,MACHINE.north(),true);s.world().modifyBlock(MACHINE,state->state.setValue(PackagerBlock.POWERED,true),true);
        s.world().modifyBlockEntity(MACHINE,FluidPackagerBlockEntity.class,be->{be.heldBox=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,4000));be.animationInward=false;be.animationTicks=PackagerBlockEntity.CYCLE;});water(s,SOURCE,0);
        sayRed(s,u,MACHINE,"Given Redstone power, it packs stored fluids into Copper Packages");
        signal(s,u,MACHINE.north(),false);s.world().modifyBlock(MACHINE,state->state.setValue(PackagerBlock.POWERED,false),true);
        s.world().modifyBlockEntity(MACHINE,FluidPackagerBlockEntity.class,be->{be.heldBox=ItemStack.EMPTY;be.animationTicks=0;});water(s,SOURCE,4000);
        var link=MACHINE.above();place(s,u,link,AllBlocks.STOCK_LINK.getDefaultState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR));
        s.overlay().showOutline(PonderPalette.BLUE,"packager_link",u.select().position(link),60);
        s.world().modifyBlockEntity(MACHINE,FluidPackagerBlockEntity.class,be->{be.heldBox=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,500));be.animationInward=false;be.animationTicks=PackagerBlockEntity.CYCLE;});water(s,SOURCE,3500);
        say(s,u,link,"Attach a Stock Link to expose fluids to logistics networks and ship exact mB orders");
        s.world().modifyBlockEntity(MACHINE,FluidPackagerBlockEntity.class,be->{be.previouslyUnwrapped=be.heldBox.copy();be.heldBox=ItemStack.EMPTY;be.animationInward=true;be.animationTicks=PackagerBlockEntity.CYCLE;});s.idle(18);water(s,SOURCE,4000);
        say(s,u,SOURCE,"Packages sent back in are unpacked into the attached storage");
        s.world().hideSection(u.select().position(SOURCE),Direction.UP);s.idle(15);
        s.world().setBlock(SOURCE,AllBlocks.BASIN.getDefaultState(),false);s.world().showSection(u.select().position(SOURCE),Direction.DOWN);s.idle(10);
        var teaItems=new net.neoforged.neoforge.items.ItemStackHandler(9);teaItems.setStackInSlot(0,new ItemStack(Items.OAK_LEAVES));
        var teaBox=CompositePackageItem.containing(teaItems,java.util.List.of(new FluidStack(Fluids.WATER,250),new FluidStack(net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),250)));
        s.world().modifyBlockEntity(MACHINE,FluidPackagerBlockEntity.class,be->{be.previouslyUnwrapped=teaBox;be.animationInward=true;be.animationTicks=PackagerBlockEntity.CYCLE;});s.idle(20);
        s.world().modifyBlockEntity(SOURCE,com.simibubi.create.content.processing.basin.BasinBlockEntity.class,be->{
            be.inputInventory.setStackInSlot(0,new ItemStack(Items.OAK_LEAVES));
            be.inputTank.getCapability().fill(new FluidStack(Fluids.WATER,250),FluidAction.EXECUTE);
            be.inputTank.getCapability().fill(new FluidStack(net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),250),FluidAction.EXECUTE);
        });
        s.overlay().showOutline(PonderPalette.GREEN,"packager_basin",u.select().position(SOURCE),60);
        say(s,u,SOURCE,"On a Basin, Brass Packages deliver items and fluids together, waiting as a whole if full");
        s.world().hideSection(u.select().position(SOURCE),Direction.UP);s.idle(15);
        s.world().setBlock(SOURCE,Blocks.BARREL.defaultBlockState(),false);s.world().showSection(u.select().position(SOURCE),Direction.DOWN);s.idle(10);
        var items=new net.neoforged.neoforge.items.ItemStackHandler(9);items.setStackInSlot(0,new ItemStack(Items.IRON_INGOT,4));var mixed=CompositePackageItem.containing(items,java.util.List.of(new FluidStack(Fluids.WATER,1000)));
        s.world().modifyBlockEntity(MACHINE,FluidPackagerBlockEntity.class,be->{be.previouslyUnwrapped=mixed;be.animationInward=true;be.animationTicks=PackagerBlockEntity.CYCLE;});s.idle(20);
        s.world().modifyBlockEntity(SOURCE,net.minecraft.world.level.block.entity.BarrelBlockEntity.class,be->be.setItem(0,new ItemStack(Items.IRON_INGOT,4)));
        s.world().modifyBlockEntity(MACHINE,FluidPackagerBlockEntity.class,be->{be.heldBox=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,1000));be.animationInward=false;be.animationTicks=PackagerBlockEntity.CYCLE;});
        say(s,u,MACHINE,"On item-only or fluid-only storage, the unsupported half is returned as its own package");s.markAsFinished();
    }
    public static void repackaging(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_repackaging","Merging Orders into Brass Packages");place(s,u,SOURCE,Blocks.BARREL.defaultBlockState());place(s,u,MACHINE,CopperDynamics.FLUID_REPACKAGER.get().defaultBlockState().setValue(PackagerBlock.FACING,Direction.EAST));
        var items=new net.neoforged.neoforge.items.ItemStackHandler(9);items.setStackInSlot(0,new ItemStack(Items.OAK_LEAVES,2));
        var a=com.simibubi.create.content.logistics.box.PackageItem.containing(items);
        var waterParcel=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,500));
        var milkParcel=FluidPackageItem.containingFluid(new FluidStack(net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),500));
        com.simibubi.create.content.logistics.box.PackageItem.setOrder(a,42,0,false,0,true,null);
        com.simibubi.create.content.logistics.box.PackageItem.setOrder(waterParcel,42,1,true,0,false,null);
        com.simibubi.create.content.logistics.box.PackageItem.setOrder(milkParcel,42,1,true,1,true,null);
        for(var parcel:java.util.List.of(a,waterParcel,milkParcel))com.simibubi.create.content.logistics.box.PackageItem.addAddress(parcel,"Workshop");
        click(s,u,SOURCE,a.copy());s.idle(12);
        click(s,u,SOURCE,waterParcel.copy());s.idle(12);
        s.world().modifyBlockEntity(SOURCE,net.minecraft.world.level.block.entity.BarrelBlockEntity.class,be->{be.setItem(0,a.copy());be.setItem(1,waterParcel.copy());be.setItem(2,milkParcel.copy());});
        s.overlay().showOutline(PonderPalette.BLUE,"repack_buffer",u.select().position(SOURCE),55);
        say(s,u,SOURCE,"Collect all item and fluid packages of an order behind the Fluid Repackager");
        s.world().modifyBlockEntity(SOURCE,net.minecraft.world.level.block.entity.BarrelBlockEntity.class,be->be.clearContent());
        var craftSlots=new net.neoforged.neoforge.items.ItemStackHandler(9);craftSlots.setStackInSlot(0,new ItemStack(Items.OAK_LEAVES,1));
        var output=CompositePackageItem.containing(craftSlots,java.util.List.of(new FluidStack(Fluids.WATER,250),new FluidStack(net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),250)));
        com.simibubi.create.content.logistics.box.PackageItem.addAddress(output,"Workshop");
        s.world().modifyBlockEntity(MACHINE,PackagerBlockEntity.class,be->{be.heldBox=output.copy();be.animationTicks=PackagerBlockEntity.CYCLE;be.animationInward=false;});
        s.overlay().showOutline(PonderPalette.GREEN,"repack_out",u.select().position(MACHINE),55);
        say(s,u,MACHINE,"Once every fragment arrives, items and fluids are merged into Brass Packages");
        s.world().modifyBlockEntity(MACHINE,PackagerBlockEntity.class,be->{be.heldBox=ItemStack.EMPTY;be.animationTicks=0;});s.idle(12);
        s.world().modifyBlockEntity(MACHINE,PackagerBlockEntity.class,be->{be.heldBox=output.copy();be.animationTicks=PackagerBlockEntity.CYCLE;be.animationInward=false;});
        say(s,u,MACHINE,"For fluid recipe orders from a Stock Keeper, each craft is packed into its own Brass Package");
        s.overlay().showOutline(PonderPalette.GREEN,"repack_ready",u.select().position(MACHINE),55);
        say(s,u,MACHINE,"Each parcel keeps the order address and is ready to unpack directly into a Basin");s.markAsFinished();
    }
    public static void bufferBasinOutput(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"buffer_basin_output","Catching Basin Outputs");
        var basin=new BlockPos(3,2,1);var pump=basin.west().below();var output=pump.north();
        place(s,u,basin,AllBlocks.BASIN.getDefaultState().setValue(com.simibubi.create.content.processing.basin.BasinBlock.FACING,Direction.WEST));
        say(s,u,basin,"After processing, Basins can pour fluids out to the side below");
        place(s,u,pump,CopperDynamics.BUFFER_PUMP.get().defaultBlockState().setValue(BufferPumpBlock.FACING,Direction.NORTH));
        s.overlay().showOutline(PonderPalette.GREEN,"basin_receiver",u.select().position(pump),70);
        say(s,u,pump,"Place a Buffer Pump here to catch the Basin's output");
        s.world().modifyBlockEntity(basin,com.simibubi.create.content.processing.basin.BasinBlockEntity.class,be->
            be.getTanks().getSecond().getPrimaryHandler().setFluid(new FluidStack(Fluids.WATER,1000)));
        s.idle(15);
        for(int i=1;i<=4;i++){
            int remaining=1000-i*250;
            s.world().modifyBlockEntity(basin,com.simibubi.create.content.processing.basin.BasinBlockEntity.class,be->{
                be.getTanks().getSecond().getPrimaryHandler().setFluid(new FluidStack(Fluids.WATER,remaining));
                // Native Basin client output particles; inventory changes are scripted because its transfer tick is server-only.
                var registries=be.getLevel().registryAccess();var tag=be.saveWithFullMetadata(registries);
                var fluids=new net.minecraft.nbt.ListTag();
                fluids.add(new FluidStack(Fluids.WATER,250).saveOptional(registries));tag.put("VisualizedFluids",fluids);
                be.readClient(tag,registries);
            });
            s.idle(5);water(s,pump,i*250);s.idle(5);
        }
        say(s,u,pump,"It collects fluid passively without rotation, storing up to 2000 mB");
        s.overlay().showOutline(PonderPalette.BLUE,"basin_inlet",u.select().fromTo(basin,pump),70);
        say(s,u,pump,"Keep the outlet horizontal so the Basin pours into the pump's side");
        tank(s,u,output,0);drive(s,u,pump,32);
        for(int i=1;i<=4;i++){liquid(s,pump,new FluidStack(Fluids.WATER,1000-i*250));water(s,output,i*250);s.idle(10);}
        say(s,u,output,"Supply rotation to send the collected fluid down the line");s.markAsFinished();
    }
    public static void fluidArm(SceneBuilder b,SceneBuildingUtil u){
        var SOURCE=new BlockPos(3,1,2);var SINK=new BlockPos(1,1,2);
        var s=start(b,"fluid_arm_setup","Setting up Mechanical Pipetting Arms");tank(s,u,SOURCE,3000);tank(s,u,SINK,0);var in=SOURCE.north();var out=SINK.north();var arm=MACHINE.north(2);
        for(var p:java.util.List.of(in,out))place(s,u,p,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.SOUTH));
        var armItem=new ItemStack(CopperDynamics.FLUID_ARM_ITEM.get());
        clickFace(s,u,in,Direction.NORTH,armItem);s.idle(7);
        s.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT,"fluid_arm_input",new net.minecraft.world.phys.AABB(in),120);
        say(s,u,in,"Hold the Arm and R-Click a Fluid Hatch or open container to select an Input");
        s.overlay().showControls(u.vector().blockSurface(out,Direction.NORTH),Pointing.DOWN,20).rightClick().withItem(armItem);s.idle(7);
        s.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT,"fluid_arm_output",new net.minecraft.world.phys.AABB(out),70);s.idle(25);
        s.overlay().showControls(u.vector().blockSurface(out,Direction.NORTH),Pointing.DOWN,30).rightClick().withItem(armItem);s.idle(7);
        s.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT,"fluid_arm_output",new net.minecraft.world.phys.AABB(out),120);
        say(s,u,out,"R-Click another target twice to switch it to an Output");
        place(s,u,arm,CopperDynamics.FLUID_ARM.get().defaultBlockState().rotate(Rotation.CLOCKWISE_180));drive(s,u,arm,32);
        s.world().modifyBlockEntity(arm,FluidArmBlockEntity.class,be->{var w=be.getLevel();be.configure(java.util.List.of(new dev.ccd.logistics.FluidArmPoint(w,in,w.getBlockState(in),Direction.NORTH,com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.Mode.TAKE),new dev.ccd.logistics.FluidArmPoint(w,out,w.getBlockState(out),Direction.NORTH,com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.Mode.DEPOSIT)));});
        armMove(s,arm,false,ItemStack.EMPTY);water(s,SOURCE,2000);
        s.world().modifyBlockEntity(arm,FluidArmBlockEntity.class,be->((dev.ccd.mixin.FluidArmAccessor)(Object)be).ccd$held(FluidArmCargoItem.containing(new FluidStack(Fluids.WATER,1000))));s.idle(12);
        armMove(s,arm,true,FluidArmCargoItem.containing(new FluidStack(Fluids.WATER,1000)));water(s,SINK,1000);
        s.world().modifyBlockEntity(arm,FluidArmBlockEntity.class,be->((dev.ccd.mixin.FluidArmAccessor)(Object)be).ccd$held(ItemStack.EMPTY));s.idle(10);
        say(s,u,arm,"Power the Arm to draw and deliver fluids in visible batches between selected points");
        s.overlay().showFilterSlotInput(u.vector().blockSurface(arm,Direction.WEST),Direction.WEST,65);
        say(s,u,arm,"Front and back panels pick the distribution mode, while the sides hold the filter slot");
        armMove(s,arm,false,ItemStack.EMPTY);water(s,SOURCE,1000);
        s.world().modifyBlockEntity(arm,FluidArmBlockEntity.class,be->((dev.ccd.mixin.FluidArmAccessor)(Object)be).ccd$held(FluidArmCargoItem.containing(new FluidStack(Fluids.WATER,1000))));s.idle(12);
        click(s,u,arm,ItemStack.EMPTY);s.idle(8);
        s.world().modifyBlockEntity(arm,FluidArmBlockEntity.class,be->((dev.ccd.mixin.FluidArmAccessor)(Object)be).ccd$held(ItemStack.EMPTY));
        say(s,u,arm,"R-Click a loaded Arm empty-handed to retrieve its carried fluid as a Copper Package");s.markAsFinished();
    }
    public static void armFilling(SceneBuilder b,SceneBuildingUtil u){
        var SOURCE=new BlockPos(3,1,2);var SINK=new BlockPos(1,1,2);
        var s=start(b,"arm_filling","Filling Items with a Pipetting Arm");tank(s,u,SOURCE,3000);var hatch=SOURCE.north();place(s,u,hatch,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.SOUTH));
        var arm=MACHINE.north(2);var p=SINK.north();depot(s,u,p,new ItemStack(Items.GLASS_BOTTLE));place(s,u,arm,CopperDynamics.FLUID_ARM.get().defaultBlockState().rotate(Rotation.CLOCKWISE_180));
        click(s,u,p,new ItemStack(CopperDynamics.FLUID_ARM_ITEM.get()));say(s,u,p,"Select a Depot or Belt as the Arm's Output");
        s.overlay().showFilterSlotInput(u.vector().blockSurface(arm,Direction.WEST),Direction.WEST,65);
        say(s,u,arm,"Hold R-Click on the side filter slot to switch to Fill Items mode");
        armPoints(s,arm,hatch,p);drive(s,u,arm,32);armMove(s,arm,false,ItemStack.EMPTY);water(s,SOURCE,2000);
        armMove(s,arm,true,FluidArmCargoItem.containing(new FluidStack(Fluids.WATER,1000)));
        var waterBottle=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.WATER);
        convert(s,p,waterBottle);
        s.world().modifyBlockEntity(arm,FluidArmBlockEntity.class,be->((dev.ccd.mixin.FluidArmAccessor)(Object)be).ccd$held(FluidArmCargoItem.containing(new FluidStack(Fluids.WATER,750))));
        say(s,u,p,"Only the needed fluid is used; the rest stays in the Arm");
        clickFace(s,u,arm,Direction.WEST,waterBottle);
        s.world().setFilterData(u.select().position(arm),FluidArmBlockEntity.class,waterBottle);
        say(s,u,arm,"Set an item in the filter slot to restrict which outputs it crafts");s.markAsFinished();
    }
    public static void ordering(SceneBuilder b,SceneBuildingUtil u){
        var s=start(b,"fluid_ordering","Restocking Fluids with Gauges");var tank=new BlockPos(2,1,1);var pack=MACHINE;var gauge=pack.south();var link=pack.above();
        tank(s,u,tank,1000);place(s,u,pack,CopperDynamics.FLUID_PACKAGER.get().defaultBlockState().setValue(PackagerBlock.FACING,Direction.SOUTH));
        place(s,u,link,AllBlocks.STOCK_LINK.getDefaultState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR));
        s.overlay().showOutline(PonderPalette.BLUE,"gauge_link",u.select().position(link),55);
        click(s,u,link,new ItemStack(CopperDynamics.FLUID_GAUGE_ITEM.get()));
        say(s,u,link,"R-Click a Stock Link before placement to connect to its logistics network");
        place(s,u,gauge,CopperDynamics.FLUID_GAUGE.get().defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        s.world().modifyBlockEntity(gauge,FluidGaugeBlockEntity.class,be->{be.addPanel(com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot.TOP_LEFT,java.util.UUID.fromString("ccd00000-0000-0000-0000-000000000001"));be.restocker=true;});
        clickFace(s,u,gauge,Direction.SOUTH,new ItemStack(Items.WATER_BUCKET));
        s.world().modifyBlockEntity(gauge,FluidGaugeBlockEntity.class,be->{var p=be.panels.get(com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot.TOP_LEFT);p.setFilter(FluidStockItem.of(new FluidStack(Fluids.WATER,1)));p.count=1000;p.upTo=true;});
        say(s,u,gauge,"Place it on a receiving Packager and pick a fluid to set its target stock in mB");
        for(int target:new int[]{1050,2000,4000}){
            s.world().modifyBlockEntity(gauge,FluidGaugeBlockEntity.class,be->be.panels.get(com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot.TOP_LEFT).count=target);
            s.idle(12);
        }
        say(s,u,gauge,"Scroll to step by 50 mB, hold Shift for whole buckets, or Ctrl for 1 mB");
        s.world().modifyBlockEntity(pack,FluidPackagerBlockEntity.class,be->{be.previouslyUnwrapped=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,3000));be.animationInward=true;be.animationTicks=PackagerBlockEntity.CYCLE;});s.idle(20);
        water(s,tank,4000);
        s.overlay().showOutline(PonderPalette.GREEN,"gauge_restocked",u.select().position(tank),55);
        say(s,u,tank,"Missing stock is ordered automatically, counting fluid packages already on the way");
        s.world().modifyBlockEntity(gauge,FluidGaugeBlockEntity.class,be->be.panels.get(com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot.TOP_LEFT).count=0);
        s.overlay().showOutline(PonderPalette.BLUE,"gauge_monitor",u.select().position(gauge),50);
        say(s,u,gauge,"Set the target to zero to monitor the fluid stock without requesting refills");s.markAsFinished();
    }
}
