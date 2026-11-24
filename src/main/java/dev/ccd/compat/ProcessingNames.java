package dev.ccd.compat;

import dev.ccd.atomizing.AtomizingRules;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Resolve names from the current language; custom recipes can provide recipe.namespace.path. */
public final class ProcessingNames {
    private ProcessingNames() {}
    public static Component describe(AtomizingRules.Selection selection) {
        if(selection==null)return Component.translatable("ccd.atomizer.processing.none");
        var id=ResourceLocation.tryParse(selection.key());
        if(id==null)return Component.translatable("ccd.atomizer.processing.custom");
        String namespace=id.getNamespace(),path=id.getPath().replace('/','.');
        String modKey="ccd.mod_name."+namespace;
        String modFallback=net.neoforged.fml.ModList.get().getModContainerById(namespace)
            .map(container->container.getModInfo().getDisplayName()).orElse(humanize(namespace));
        var mod=Component.translatableWithFallback(modKey,modFallback);
        String[] keys={"recipe."+namespace+"."+path,
            "recipe."+namespace+".fan_"+path,namespace+".recipe.fan_"+path,
            namespace+".recipe."+path,"ccd.processing."+namespace+"."+path};
        Component name=null;
        for(String key:keys)if(Language.getInstance().has(key)){name=Component.translatable(key);break;}
        if(name==null)name=Component.literal(humanize(path));
        return Component.translatable("ccd.atomizer.processing.name",mod,name);
    }
    private static String humanize(String path){
        return java.util.Arrays.stream(path.split("[_.]+"))
            .filter(part->!part.isEmpty()).map(part->Character.toUpperCase(part.charAt(0))+part.substring(1))
            .collect(java.util.stream.Collectors.joining(" "));
    }
}
