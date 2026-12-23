package mods.betterfoliage;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Applies the vanilla or Sodium chunk rendering mixins, depending on which renderer is present.
 */
public class MixinConnector implements IMixinConfigPlugin {

    private final boolean sodium = isModPresent("sodium");

    private static boolean isModPresent(String modId) {
        try {
            return net.neoforged.fml.loading.LoadingModList.get().getModFileById(modId) != null;
        } catch (Throwable e) {
            return false;
        }
    }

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
        if (simpleName.equals("MixinChunkRebuildTask")) {
            return false;
        }
        if (simpleName.startsWith("MixinChunkRebuildTask") || simpleName.startsWith("MixinBlockRenderDispatcher")) {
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
