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
        var selection=new java.util.ArrayList<net.minecraft.core.BlockPos>();
        for(int distance=1;distance<=sprinkler.reach();distance++) {
            int radius=sprinkler.layerRadius(distance);
            var center=p.relative(sprinkler.direction(),distance);
            for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++) {
                var target=center.offset(x,0,z);
                if(sprinkler.covered(target))selection.add(target);
            }
        }
        net.createmod.catnip.outliner.Outliner.getInstance().showCluster(java.util.List.of("ccd_sprinkler",p),selection)
            .colored(0xffffff).disableLineNormals().lineWidth(1/16f)
            .withFaceTexture(com.simibubi.create.AllSpecialTextures.HIGHLIGHT_CHECKERED);
    }
}
