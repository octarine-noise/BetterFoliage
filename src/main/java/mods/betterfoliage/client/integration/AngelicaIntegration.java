package mods.betterfoliage.client.integration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Angelica / NotFine overwrites {@code Block.shouldSideBeRendered}. Neighboring
 * faces that touch a round log then stay culled, because the original Better
 * Foliage hook never runs on those overwritten methods.
 *
 * Angelica also skips light lookups for opaque logs and reads light through
 * WorldSlice, so the round-log lighting fix is applied here as well.
 *
 * This class is loaded from the coremod transformer, so it must not reference
 * Minecraft classes. The runtime overrides stay on {@code Hooks}.
 */
public class AngelicaIntegration {
    public static final AngelicaIntegration INSTANCE = new AngelicaIntegration();

    private static final Logger log = LogManager.getLogger("BetterFoliage");
    private static final String HOOK_OWNER = "mods/betterfoliage/client/Hooks";
    private static final String HOOK_NAME = "shouldRenderBlockSideOverride";
    private static final String SIDE_DESC_MCP = "(Lnet/minecraft/world/IBlockAccess;IIII)Z";
    private static final String SIDE_DESC_OBF = "(Lahl;IIII)Z";
    private static final String LIGHT_DESC = "(IIII)I";

    public static byte[] hookRoundLogFaces(String transformedName, byte[] classData) {
        ClassNode classNode = new ClassNode();
        new ClassReader(classData).accept(classNode, 0);
        boolean changed = false;
        boolean leafUtil = "jss.notfine.util.LeafRenderUtil".equals(transformedName);

        for (MethodNode method : classNode.methods) {
            boolean leafMethod = leafUtil
                && "shouldSideBeRendered".equals(method.name)
                && isSideDescriptor(method.desc)
                && (method.access & Opcodes.ACC_STATIC) != 0;
            boolean blockMethod = isBlockSideMethod(method);
            if (!leafMethod && !blockMethod) continue;
            if (alreadyHooked(method, HOOK_NAME)) continue;

            int accessLocal = leafMethod ? 0 : 1;
            String hookDesc = hookDescriptor(method.desc);
            List<AbstractInsnNode> returns = new ArrayList<AbstractInsnNode>();
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.IRETURN) returns.add(insn);
            }
            if (returns.isEmpty()) continue;

            for (AbstractInsnNode ret : returns) {
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, accessLocal));
                hook.add(new VarInsnNode(Opcodes.ILOAD, accessLocal + 1));
                hook.add(new VarInsnNode(Opcodes.ILOAD, accessLocal + 2));
                hook.add(new VarInsnNode(Opcodes.ILOAD, accessLocal + 3));
                hook.add(new VarInsnNode(Opcodes.ILOAD, accessLocal + 4));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, HOOK_NAME, hookDesc, false));
                method.instructions.insertBefore(ret, hook);
            }
            changed = true;
        }

        if (!changed) return classData;
        log.info("Applying Angelica round log face override to " + transformedName);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);
        return writer.toByteArray();
    }

    public static byte[] hookRoundLogSupport(String transformedName, byte[] classData) {
        if (transformedName == null || classData == null) return classData;
        ClassNode classNode = new ClassNode();
        new ClassReader(classData).accept(classNode, 0);
        boolean changed = false;

        if (isLightAccessClass(transformedName)) {
            changed |= hookLightBrightness(classNode);
        }
        if ("net.minecraft.block.Block".equals(transformedName)) {
            changed |= hookCanRenderInPass(classNode);
        }
        if ("net.minecraft.client.renderer.RenderBlocks".equals(transformedName)) {
            changed |= hookRenderBlockByRenderType(classNode);
        }
        if ("com.gtnewhorizons.angelica.rendering.celeritas.light.LightDataCache".equals(transformedName)) {
            changed |= hookLightDataCache(classNode);
        }

        if (!changed) return classData;
        log.info("Applying round log lighting support to " + transformedName);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        classNode.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isLightAccessClass(String transformedName) {
        return "net.minecraft.world.World".equals(transformedName)
            || "net.minecraft.world.ChunkCache".equals(transformedName)
            || "com.gtnewhorizons.angelica.rendering.celeritas.world.WorldSlice".equals(transformedName);
    }

    private static boolean hookLightBrightness(ClassNode classNode) {
        boolean changed = false;
        String access = accessDescriptor(classNode);
        for (MethodNode method : classNode.methods) {
            if ((method.access & Opcodes.ACC_STATIC) != 0) continue;
            if (!LIGHT_DESC.equals(method.desc)) continue;
            if (!isLightBrightnessMethod(method.name)) continue;
            if (alreadyHooked(method, "chooseRoundLogLightBrightness")) continue;

            List<AbstractInsnNode> returns = returns(method, Opcodes.IRETURN);
            if (returns.isEmpty()) continue;
            for (AbstractInsnNode ret : returns) {
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 1));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 2));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 3));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 4));
                hook.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    HOOK_OWNER,
                    "chooseRoundLogLightBrightness",
                    "(I" + access + "IIII)I",
                    false
                ));
                method.instructions.insertBefore(ret, hook);
            }
            changed = true;
        }
        return changed;
    }

    private static boolean hookCanRenderInPass(ClassNode classNode) {
        boolean changed = false;
        String block = blockDescriptor(classNode);
        for (MethodNode method : classNode.methods) {
            if ((method.access & Opcodes.ACC_STATIC) != 0) continue;
            if (!"canRenderInPass".equals(method.name) || !"(I)Z".equals(method.desc)) continue;
            if (alreadyHooked(method, "canRenderRoundLogInPass")) continue;

            List<AbstractInsnNode> returns = returns(method, Opcodes.IRETURN);
            for (AbstractInsnNode ret : returns) {
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 1));
                hook.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    HOOK_OWNER,
                    "canRenderRoundLogInPass",
                    "(Z" + block + "I)Z",
                    false
                ));
                method.instructions.insertBefore(ret, hook);
            }
            changed = !returns.isEmpty();
        }
        return changed;
    }

    private static boolean hookRenderBlockByRenderType(ClassNode classNode) {
        boolean obfuscated = "blm".equals(classNode.name);
        String owner = classNode.name;
        String field = obfuscated ? "a" : "blockAccess";
        String access = obfuscated ? "Lahl;" : "Lnet/minecraft/world/IBlockAccess;";
        String block = obfuscated ? "Laji;" : "Lnet/minecraft/block/Block;";
        String methodDesc = "(" + block + "III)Z";

        for (MethodNode method : classNode.methods) {
            if ((method.access & Opcodes.ACC_STATIC) != 0) continue;
            if (!methodDesc.equals(method.desc)) continue;
            if (!"renderBlockByRenderType".equals(method.name)
                && !"func_147805_b".equals(method.name)
                && !"b".equals(method.name)) continue;
            if (alreadyHooked(method, "skipRoundLogTranslucentPass")) continue;

            LabelNode cont = new LabelNode();
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hook.add(new FieldInsnNode(Opcodes.GETFIELD, owner, field, access));
            hook.add(new VarInsnNode(Opcodes.ILOAD, 2));
            hook.add(new VarInsnNode(Opcodes.ILOAD, 3));
            hook.add(new VarInsnNode(Opcodes.ILOAD, 4));
            hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
            hook.add(new MethodInsnNode(
                Opcodes.INVOKESTATIC,
                HOOK_OWNER,
                "skipRoundLogTranslucentPass",
                "(" + access + "III" + block + ")Z",
                false
            ));
            hook.add(new JumpInsnNode(Opcodes.IFEQ, cont));
            hook.add(new InsnNode(Opcodes.ICONST_1));
            hook.add(new InsnNode(Opcodes.IRETURN));
            hook.add(cont);
            method.instructions.insert(hook);
            return true;
        }
        return false;
    }

    private static boolean hookLightDataCache(ClassNode classNode) {
        for (MethodNode method : classNode.methods) {
            if (!"compute".equals(method.name) || !"(III)I".equals(method.desc)) continue;
            if (alreadyHooked(method, "overrideAngelicaRoundLogLight")) continue;

            List<AbstractInsnNode> returns = returns(method, Opcodes.IRETURN);
            if (returns.isEmpty()) return false;
            for (AbstractInsnNode ret : returns) {
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hook.add(new FieldInsnNode(
                    Opcodes.GETFIELD,
                    classNode.name,
                    "world",
                    "Lnet/minecraft/world/IBlockAccess;"
                ));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 1));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 2));
                hook.add(new VarInsnNode(Opcodes.ILOAD, 3));
                hook.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    HOOK_OWNER,
                    "overrideAngelicaRoundLogLight",
                    "(ILnet/minecraft/world/IBlockAccess;III)I",
                    false
                ));
                method.instructions.insertBefore(ret, hook);
            }
            return true;
        }
        return false;
    }

    private static boolean isLightBrightnessMethod(String name) {
        return "getLightBrightnessForSkyBlocks".equals(name)
            || "func_72802_i".equals(name)
            || "c".equals(name);
    }

    private static String accessDescriptor(ClassNode classNode) {
        return "ahb".equals(classNode.name) || "ahr".equals(classNode.name)
            ? "Lahl;"
            : "Lnet/minecraft/world/IBlockAccess;";
    }

    private static String blockDescriptor(ClassNode classNode) {
        return "aji".equals(classNode.name) ? "Laji;" : "Lnet/minecraft/block/Block;";
    }

    private static List<AbstractInsnNode> returns(MethodNode method, int opcode) {
        List<AbstractInsnNode> found = new ArrayList<AbstractInsnNode>();
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() == opcode) found.add(insn);
        }
        return found;
    }

    private static boolean isBlockSideMethod(MethodNode method) {
        if ((method.access & Opcodes.ACC_STATIC) != 0) return false;
        if (!isSideDescriptor(method.desc)) return false;
        return "shouldSideBeRendered".equals(method.name)
            || "func_149646_a".equals(method.name)
            || "a".equals(method.name);
    }

    private static boolean isSideDescriptor(String desc) {
        return SIDE_DESC_MCP.equals(desc) || SIDE_DESC_OBF.equals(desc);
    }

    private static String hookDescriptor(String methodDesc) {
        String access = methodDesc.contains("Lahl;") ? "Lahl;" : "Lnet/minecraft/world/IBlockAccess;";
        return "(Z" + access + "IIII)Z";
    }

    private static boolean alreadyHooked(MethodNode method, String hookName) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (HOOK_OWNER.equals(call.owner) && hookName.equals(call.name)) return true;
            }
        }
        return false;
    }
}
