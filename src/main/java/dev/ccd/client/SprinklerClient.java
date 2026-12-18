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
            if(diffuser.reach()>0)
                net.createmod.catnip.outliner.Outliner.getInstance().showAABB(java.util.List.of("ccd_diffuser_bounds",p),
                    diffuser.coverageBounds()).colored(0x71b9d9).lineWidth(1/32f);
            return;
        }
        if(!mc.player.getMainHandItem().is(net.neoforged.neoforge.common.Tags.Items.TOOLS_WRENCH))return;
        net.createmod.catnip.outliner.Outliner.getInstance().showAABB(java.util.List.of("ccd_sprinkler_bounds",p),
            sprinkler.coverageBounds()).colored(0x71b9d9).lineWidth(1/32f);
    }
}
