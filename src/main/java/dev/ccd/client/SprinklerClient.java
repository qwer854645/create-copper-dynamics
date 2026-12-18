package dev.ccd.client;

@net.neoforged.fml.common.EventBusSubscriber(modid="ccd",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class SprinklerClient {
    @net.neoforged.bus.api.SubscribeEvent
    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.level==null||mc.player==null||!com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(mc.player)
            ||!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
            ||!(mc.level.getBlockEntity(hit.getBlockPos()) instanceof dev.ccd.content.SprinklerBlockEntity sprinkler))return;
        var p=hit.getBlockPos();
        if(sprinkler instanceof dev.ccd.content.AtomizerDiffuserBlockEntity diffuser) {
            if(diffuser.reach()>0)
                net.createmod.catnip.outliner.Outliner.getInstance().showAABB(java.util.List.of("ccd_diffuser_bounds",p),
                    diffuser.coverageBounds()).colored(0x71b9d9).lineWidth(1/32f);
            return;
        }
        var selection=new java.util.HashSet<net.minecraft.core.BlockPos>();
        for(int distance=1;distance<=sprinkler.reach();distance++) {
            int radius=sprinkler.layerRadius(distance);
            for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++) {
                var target=sprinkler.targetAt(distance,x,z);
                if(sprinkler.covered(target))selection.add(target);
            }
        }
        var edges=new java.util.HashSet<Edge>();
        for(var cell:selection)for(int axis=0;axis<3;axis++)for(int a=0;a<2;a++)for(int b=0;b<2;b++) {
            int[] offset=new int[3];offset[(axis+1)%3]=a;offset[(axis+2)%3]=b;
            edges.add(new Edge(cell.offset(offset[0],offset[1],offset[2]),axis));
        }
        for(var edge:edges) {
            boolean[] filled=new boolean[4];int count=0;
            for(int a=0;a<2;a++)for(int b=0;b<2;b++) {
                int[] offset=new int[3];offset[(edge.axis+1)%3]=a-1;offset[(edge.axis+2)%3]=b-1;
                if(selection.contains(edge.start.offset(offset[0],offset[1],offset[2]))) {filled[a*2+b]=true;count++;}
            }
            // Two adjacent voxels form a flat surface: its grid seam is not an outline.
            if(count==0||count==4||count==2&&!(filled[0]&&filled[3]||filled[1]&&filled[2]))continue;
            var start=net.minecraft.world.phys.Vec3.atLowerCornerOf(edge.start);
            var end=start.add(edge.axis==0?1:0,edge.axis==1?1:0,edge.axis==2?1:0);
            net.createmod.catnip.outliner.Outliner.getInstance().showLine(java.util.List.of("ccd_sprinkler_edge",p,edge),start,end)
                .colored(0x71b9d9).lineWidth(1/32f);
        }
    }
    private record Edge(net.minecraft.core.BlockPos start,int axis) {}
}
