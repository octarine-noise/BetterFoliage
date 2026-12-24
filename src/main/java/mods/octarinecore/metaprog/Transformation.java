package mods.octarinecore.metaprog;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import mods.octarinecore.Utils;
import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static mods.octarinecore.metaprog.Reflection.Namespace.MCP;
import static mods.octarinecore.metaprog.Reflection.Namespace.OBF;

public final class Transformation {
    private Transformation() {}

    @IFMLLoadingPlugin.TransformerExclusions({
        "mods.octarinecore.metaprog",
        "kotlin"
    })
    public static class ASMPlugin implements IFMLLoadingPlugin {
        public final Class<?>[] classes;

        public ASMPlugin(Class<?>... classes) {
            this.classes = classes;
        }

        @Override
        public String[] getASMTransformerClass() {
            String[] names = new String[classes.length];
            for (int i = 0; i < classes.length; i++) {
                names[i] = classes[i].getName();
            }
            return names;
        }

        @Override
        public String getAccessTransformerClass() {
            return null;
        }

        @Override
        public String getModContainerClass() {
            return null;
        }

        @Override
        public String getSetupClass() {
            return null;
        }

        @Override
        public void injectData(java.util.Map<String, Object> data) {
        }
    }

    public static class Transformer implements IClassTransformer {
        public final Logger log = LogManager.getLogger(this);
        public Reflection.Namespace environment = MCP;
        public List<Utils.Pair<Reflection.MethodRef, Consumer<MethodTransformContext>>> transformers =
            new ArrayList<Utils.Pair<Reflection.MethodRef, Consumer<MethodTransformContext>>>();

        public boolean transformMethod(Reflection.MethodRef method, Consumer<MethodTransformContext> trans) {
            return transformers.add(new Utils.Pair<Reflection.MethodRef, Consumer<MethodTransformContext>>(method, trans));
        }

        @Override
        public byte[] transform(String name, String transformedName, byte[] classData) {
            if (classData == null) return null;
            if (name != null && !name.equals(transformedName)) environment = OBF;

            ClassNode classNode = new ClassNode();
            ClassReader reader = new ClassReader(classData);
            reader.accept(classNode, 0);
            boolean workDone = false;

            List<Utils.Pair<Consumer<MethodTransformContext>, MethodNode>> transformations =
                new ArrayList<Utils.Pair<Consumer<MethodTransformContext>, MethodNode>>();
            for (Utils.Pair<Reflection.MethodRef, Consumer<MethodTransformContext>> transformer : transformers) {
                if (transformedName == null || !transformedName.equals(transformer.first.parentClass.mcpName)) {
                    transformations.add(new Utils.Pair<Consumer<MethodTransformContext>, MethodNode>(transformer.second, null));
                    continue;
                }
                log.debug("Found class: " + name + " -> " + transformedName);
                log.debug("  searching: " + transformer.first.name(OBF) + " " + transformer.first.asmDescriptor(OBF)
                    + " -> " + transformer.first.name(MCP) + " " + transformer.first.asmDescriptor(MCP));
                MethodNode found = null;
                for (MethodNode method : classNode.methods) {
                    log.debug("             " + method.name + " " + method.desc);
                    if ((method.name.equals(transformer.first.name(MCP)) && method.desc.equals(transformer.first.asmDescriptor(MCP)))
                        || (method.name.equals(transformer.first.name(OBF)) && method.desc.equals(transformer.first.asmDescriptor(OBF)))) {
                        found = method;
                        break;
                    }
                }
                transformations.add(new Utils.Pair<Consumer<MethodTransformContext>, MethodNode>(transformer.second, found));
            }

            for (Utils.Pair<Consumer<MethodTransformContext>, MethodNode> item : transformations) {
                if (item.second == null) continue;
                synchronized (item.second) {
                    try {
                        Consumer<MethodTransformContext> trans = item.first;
                        MethodTransformContext ctx = new MethodTransformContext(item.second, environment);
                        trans.accept(ctx);
                        workDone = true;
                    } catch (Throwable e) {
                        log.warn("Error transforming method " + item.second.name + " " + item.second.desc);
                    }
                }
            }

            if (!workDone) return classData;
            ClassWriter writer = new ClassWriter(0);
            classNode.accept(writer);
            return writer.toByteArray();
        }
    }

    public static class MethodTransformContext {
        public final MethodNode method;
        public final Reflection.Namespace environment;

        public MethodTransformContext(MethodNode method, Reflection.Namespace environment) {
            this.method = method;
            this.environment = environment;
        }

        public AbstractInsnNode find(AbstractInsnNode start, Predicate<AbstractInsnNode> predicate) {
            AbstractInsnNode current = start;
            while (current != null && !predicate.test(current)) current = current.getNext();
            return current;
        }

        public AbstractInsnNode find(Predicate<AbstractInsnNode> predicate) {
            return find(method.instructions.getFirst(), predicate);
        }

        public AbstractInsnNode find(int opcode) {
            return find(insn -> insn.getOpcode() == opcode);
        }

        public InstructionList insertAfter(AbstractInsnNode insn, Consumer<InstructionList> init) {
            InstructionList list = new InstructionList(environment);
            init.accept(list);
            for (int i = list.list.size() - 1; i >= 0; i--) {
                method.instructions.insert(insn, list.list.get(i));
            }
            return list;
        }

        public InstructionList insertBefore(AbstractInsnNode insn, Consumer<InstructionList> init) {
            InstructionList list = new InstructionList(environment);
            init.accept(list);
            for (AbstractInsnNode node : list.list) {
                method.instructions.insertBefore(insn, node);
            }
            return list;
        }

        public void remove(Utils.Pair<AbstractInsnNode, AbstractInsnNode> range) {
            AbstractInsnNode current = range.first;
            while (current != null && current != range.second) {
                AbstractInsnNode next = current.getNext();
                method.instructions.remove(current);
                current = next;
            }
            if (current != null) method.instructions.remove(current);
        }

        public void replace(Utils.Pair<AbstractInsnNode, AbstractInsnNode> range, Consumer<InstructionList> init) {
            AbstractInsnNode beforeInsn = range.first.getPrevious();
            remove(range);
            insertAfter(beforeInsn, init);
        }

        public Predicate<AbstractInsnNode> varinsn(int opcode, int idx) {
            return insn -> insn.getOpcode() == opcode && insn instanceof VarInsnNode && ((VarInsnNode) insn).var == idx;
        }
    }

    public static class InstructionList {
        public final Reflection.Namespace environment;
        public final List<AbstractInsnNode> list = new ArrayList<AbstractInsnNode>();

        public InstructionList(Reflection.Namespace environment) {
            this.environment = environment;
        }

        public boolean varinsn(int opcode, int idx) {
            return list.add(new VarInsnNode(opcode, idx));
        }

        public boolean invokeStatic(Reflection.MethodRef target) {
            return invokeStatic(target, false);
        }

        public boolean invokeStatic(Reflection.MethodRef target, boolean isInterface) {
            return list.add(new MethodInsnNode(
                Opcodes.INVOKESTATIC,
                target.parentClass.name(environment).replace(".", "/"),
                target.name(environment),
                target.asmDescriptor(environment),
                isInterface
            ));
        }

        public boolean getField(Reflection.FieldRef target) {
            return list.add(new FieldInsnNode(
                Opcodes.GETFIELD,
                target.parentClass.name(environment).replace(".", "/"),
                target.name(environment),
                target.asmDescriptor(environment)
            ));
        }
    }
}
