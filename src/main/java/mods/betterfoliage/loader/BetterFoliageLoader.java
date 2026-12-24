package mods.betterfoliage.loader;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import mods.betterfoliage.client.integration.AngelicaIntegration;
import mods.octarinecore.metaprog.Transformation;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;

// Angelica's mixin transformer is registered at sort 0. Running after it lets the
// Angelica integration hook the shouldSideBeRendered methods Angelica overwrites.
// Stay below FML deobfuscation (1000) so the other hooks still see obfuscated names.
@IFMLLoadingPlugin.SortingIndex(1)
@IFMLLoadingPlugin.TransformerExclusions({
    "mods.betterfoliage.loader",
    "mods.betterfoliage.client.integration.AngelicaIntegration",
    "mods.octarinecore.metaprog",
    "kotlin",
    "mods.betterfoliage.kotlin"
})
public class BetterFoliageLoader extends Transformation.ASMPlugin {
    public BetterFoliageLoader() {
        super(BetterFoliageTransformer.class);
    }

    public static class BetterFoliageTransformer extends Transformation.Transformer {

    public BetterFoliageTransformer() {
        if (FMLLaunchHandler.side().isClient()) setupClient();
    }

    @Override
    public byte[] transform(String name, String transformedName, byte[] classData) {
        classData = super.transform(name, transformedName, classData);
        if (classData == null || !FMLLaunchHandler.side().isClient()) return classData;
        classData = AngelicaIntegration.hookRoundLogFaces(transformedName, classData);
        return AngelicaIntegration.hookRoundLogSupport(transformedName, classData);
    }

    public void setupClient() {
        transformMethod(Refs.INSTANCE.renderBlockByRenderType, ctx -> {
            AbstractInsnNode found = ctx.find(ctx.varinsn(Opcodes.ISTORE, 5));
            if (found != null) {
                ctx.insertAfter(found, list -> {
                    log.info("Applying block render type override");
                    list.varinsn(Opcodes.ALOAD, 0);
                    list.getField(Refs.INSTANCE.blockAccess);
                    list.varinsn(Opcodes.ILOAD, 2);
                    list.varinsn(Opcodes.ILOAD, 3);
                    list.varinsn(Opcodes.ILOAD, 4);
                    list.varinsn(Opcodes.ALOAD, 1);
                    list.varinsn(Opcodes.ILOAD, 5);
                    list.invokeStatic(Refs.INSTANCE.getRenderTypeOverride);
                    list.varinsn(Opcodes.ISTORE, 5);
                });
            } else {
                log.warn("Failed to apply block render type override!");
            }
        });

        transformMethod(Refs.INSTANCE.doVoidFogParticles, ctx -> {
            AbstractInsnNode found = ctx.find(Opcodes.IINC);
            if (found != null) {
                ctx.insertBefore(found, list -> {
                    log.info("Applying random display tick call hook");
                    list.varinsn(Opcodes.ALOAD, 10);
                    list.varinsn(Opcodes.ALOAD, 0);
                    list.varinsn(Opcodes.ILOAD, 7);
                    list.varinsn(Opcodes.ILOAD, 8);
                    list.varinsn(Opcodes.ILOAD, 9);
                    list.invokeStatic(Refs.INSTANCE.onRandomDisplayTick);
                });
            } else {
                log.warn("Failed to apply random display tick call hook!");
            }
        });

        transformMethod(Refs.INSTANCE.pushEntity, ctx -> {
            AbstractInsnNode found = ctx.find(Opcodes.IASTORE);
            if (found != null) {
                ctx.insertBefore(found, list -> {
                    log.info("Applying Shaders.pushEntity() block id override");
                    list.varinsn(Opcodes.ALOAD, 1);
                    list.invokeStatic(Refs.INSTANCE.getBlockIdOverride);
                });
            } else {
                log.warn("Failed to apply Shaders.pushEntity() block id override!");
            }
        });

        transformMethod(Refs.INSTANCE.getAmbientOcclusionLightValue, ctx -> {
            AbstractInsnNode found = ctx.find(Opcodes.FRETURN);
            if (found != null) {
                ctx.insertBefore(found, list -> {
                    log.info("Applying Block.getAmbientOcclusionLightValue() override");
                    list.varinsn(Opcodes.ALOAD, 0);
                    list.invokeStatic(Refs.INSTANCE.getAmbientOcclusionLightValueOverride);
                });
            } else {
                log.warn("Failed to apply Block.getAmbientOcclusionLightValue() override!");
            }
        });

        transformMethod(Refs.INSTANCE.getUseNeighborBrightness, ctx -> {
            AbstractInsnNode found = ctx.find(Opcodes.IRETURN);
            if (found != null) {
                ctx.insertBefore(found, list -> {
                    log.info("Applying Block.getUseNeighborBrightness() override");
                    list.varinsn(Opcodes.ALOAD, 0);
                    list.invokeStatic(Refs.INSTANCE.getUseNeighborBrightnessOverride);
                });
            } else {
                log.warn("Failed to apply Block.getUseNeighborBrightness() override!");
            }
        });

        transformMethod(Refs.INSTANCE.shouldSideBeRendered, ctx -> {
            AbstractInsnNode found = ctx.find(Opcodes.IRETURN);
            if (found != null) {
                ctx.insertBefore(found, list -> {
                    log.info("Applying Block.shouldSideBeRendered() override");
                    list.varinsn(Opcodes.ALOAD, 1);
                    list.varinsn(Opcodes.ILOAD, 2);
                    list.varinsn(Opcodes.ILOAD, 3);
                    list.varinsn(Opcodes.ILOAD, 4);
                    list.varinsn(Opcodes.ILOAD, 5);
                    list.invokeStatic(Refs.INSTANCE.shouldRenderBlockSideOverride);
                });
            } else {
                log.warn("Failed to apply Block.shouldSideBeRendered() override!");
            }
        });
    }
    }
}
