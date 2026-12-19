package dev.ccd.client;

@net.neoforged.fml.common.EventBusSubscriber(modid="ccd",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class SprinklerClient {
    @net.neoforged.bus.api.SubscribeEvent
    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.level==null||mc.player==null
            ||!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
            ||!(mc.level.getBlockEntity(hit.getBlockPos()) instanceof dev.ccd.content.SprinklerBlockEntity sprinkler))return;
        var p=hit.getBlockPos();
        if(sprinkler instanceof dev.ccd.content.AtomizerDiffuserBlockEntity diffuser) {
            if(!com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(mc.player))return;
            if(diffuser.reach()>0) {
                var space=dev.ccd.compat.SableIrrigation.space(mc.level,p);
                var box=diffuser.coverageBounds();
                for(int axis=0;axis<3;axis++)for(int a=0;a<2;a++)for(int b=0;b<2;b++){
                    double[] from={box.minX,box.minY,box.minZ},to={box.minX,box.minY,box.minZ};
                    double[] max={box.maxX,box.maxY,box.maxZ};
                    from[(axis+1)%3]=to[(axis+1)%3]=a==0?from[(axis+1)%3]:max[(axis+1)%3];
                    from[(axis+2)%3]=to[(axis+2)%3]=b==0?from[(axis+2)%3]:max[(axis+2)%3];
                    to[axis]=max[axis];
                    net.createmod.catnip.outliner.Outliner.getInstance().showLine(java.util.List.of("ccd_diffuser_edge",p,axis,a,b),
                        dev.ccd.compat.SableIrrigation.toWorld(space,new net.minecraft.world.phys.Vec3(from[0],from[1],from[2])),
                        dev.ccd.compat.SableIrrigation.toWorld(space,new net.minecraft.world.phys.Vec3(to[0],to[1],to[2])))
                        .colored(0x71b9d9).lineWidth(1/32f);
                }
            }
            return;
        }
    }
}
