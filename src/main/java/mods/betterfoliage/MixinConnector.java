package mods.betterfoliage;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies either the vanilla (and Indigo) or the Sodium chunk rendering mixins, depending on which renderer is present.
 */
public class MixinConnector implements IMixinConfigPlugin {

    private static final Set<String> VANILLA_ONLY = new HashSet<>(Arrays.asList(
            "MixinClientWorldAnimateTick",
            "MixinVanillaChunkRendererDispatcher"
    ));

    private final boolean sodium = FabricLoader.getInstance().isModLoaded("sodium");
    private final boolean indigo = FabricLoader.getInstance().isModLoaded("fabric-renderer-indigo");

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (simpleName.startsWith("MixinSodium")) {
            return sodium;
        }
        if (simpleName.startsWith("MixinIndigo")) {
            return indigo && !sodium;
        }
        if (VANILLA_ONLY.contains(simpleName)) {
            return !sodium;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
