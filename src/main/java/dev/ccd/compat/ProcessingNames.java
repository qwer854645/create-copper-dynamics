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
        String exact=switch(namespace){
            case "create" -> "create.recipe.fan_"+(path.equals("splashing")?"washing":path);
            case "dndesires" -> "create.recipe.fan_"+path;
            case "createnuclear" -> "createnuclear."+path+".fan.recipe";
            case "create_shimmer" -> "createshimmer.recipe.fan_"+path;
            case "create_dragons_plus" -> "recipe.create_dragons_plus.fan_"+(path.startsWith("coloring_")?"coloring":path);
            default -> "recipe."+namespace+"."+path;
        };
        String[] keys={exact,"recipe."+namespace+"."+path,
            "recipe."+namespace+".fan_"+path,namespace+".recipe.fan_"+path,
            namespace+".recipe."+path,
            namespace+".recipe.mekanism.fan_"+path,
            namespace+".recipe.immersiveengineering.fan_"+path,
            namespace+".recipe.anvilcraft.fan_"+path,
            namespace.equals("ccd")?"ccd.processing.ccd."+path:exact};
        Component name=null;
        for(String key:keys)if(Language.getInstance().has(key)){name=Component.translatable(key);break;}
        if(name==null)name=Component.translatable("ccd.atomizer.processing.custom");
        return Component.translatable("ccd.atomizer.processing.name",mod,name);
    }
    private static String humanize(String path){
        return java.util.Arrays.stream(path.split("[_.]+"))
            .filter(part->!part.isEmpty()).map(part->Character.toUpperCase(part.charAt(0))+part.substring(1))
            .collect(java.util.stream.Collectors.joining(" "));
    }
}
