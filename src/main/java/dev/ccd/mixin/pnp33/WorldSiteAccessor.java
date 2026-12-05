package dev.ccd.mixin.pnp33;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Pseudo @Mixin(targets="de.devin.pipesnphysics.engine.bridge.WorldSite",remap=false)
public interface WorldSiteAccessor {
 @Accessor("level") Level ccd$level();
}
