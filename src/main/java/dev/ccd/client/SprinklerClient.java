package dev.ccd.client;

@net.neoforged.fml.common.EventBusSubscriber(modid="ccd",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class SprinklerClient {
    @net.neoforged.bus.api.SubscribeEvent
    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.level==null||mc.player==null||!mc.player.getMainHandItem().is(net.neoforged.neoforge.common.Tags.Items.TOOLS_WRENCH)
            ||!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
            ||!(mc.level.getBlockEntity(hit.getBlockPos()) instanceof dev.ccd.content.SprinklerBlockEntity sprinkler))return;
        int r=sprinkler.radius();var p=hit.getBlockPos();
        net.createmod.catnip.outliner.Outliner.getInstance().showAABB(java.util.List.of("ccd_sprinkler",p),
            new net.minecraft.world.phys.AABB(p.getX()-r,p.getY()-8,p.getZ()-r,p.getX()+r+1,p.getY(),p.getZ()+r+1))
            .colored(0x71b9d9).lineWidth(1/32f);
    }
}
