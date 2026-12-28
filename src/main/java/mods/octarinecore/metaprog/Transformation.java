package mods.octarinecore.metaprog;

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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * File-level holder matching Transformation.kt. Transformer types are nested so the conversion stays 1:1.
 */
public final class Transformation {

    private Transformation() {}

    /**
     * Base class for convenient bytecode transformers.
     */
    public static class Transformer implements IClassTransformer {

        public final Logger log = LogManager.getLogger(this);

        /** The list of transformers and targets. */
        public List<Utils.Pair<Reflection.MethodRef, Consumer<MethodTransformContext>>> methodTransformers =
            new ArrayList<Utils.Pair<Reflection.MethodRef, Consumer<MethodTransformContext>>>();

        /** Add a transformation to perform. Call this during instance initialization. */
        public boolean transformMethod(Reflection.MethodRef method, Consumer<MethodTransformContext> trans) {
            return methodTransformers.add(Utils.Pair.of(method, trans));
        }

        @Override
        public byte[] transform(String name, String transformedName, byte[] classData) {
            if (classData == null) return null;
            ClassNode classNode = new ClassNode();
            ClassReader reader = new ClassReader(classData);
            reader.accept(classNode, 0);
            boolean workDone = false;
            int writerFlags = 0;

            synchronized (this) {
                for (Utils.Pair<Reflection.MethodRef, Consumer<MethodTransformContext>> entry : methodTransformers) {
                    Reflection.MethodRef targetMethod = entry.first;
                    Consumer<MethodTransformContext> transform = entry.second;
                    if (!transformedName.equals(targetMethod.parentClass.name)) continue;

                    for (MethodNode method : classNode.methods) {
                        Reflection.Namespace namespace = null;
                        for (Reflection.Namespace candidate : Reflection.Namespace.values()) {
                            if (method.name.equals(targetMethod.name(candidate))
                                && method.desc.equals(targetMethod.asmDescriptor(candidate))) {
                                namespace = candidate;
                                break;
                            }
                        }
                        if (namespace == null) continue;
                        switch (namespace) {
                            case MCP:
                                log.info("Found method " + targetMethod.parentClass.name + "." + targetMethod.name(Reflection.Namespace.MCP) + " " + targetMethod.asmDescriptor(Reflection.Namespace.MCP));
                                break;
                            case SRG:
                                log.info("Found method " + targetMethod.parentClass.name + "." + targetMethod.name(namespace) + " " + targetMethod.asmDescriptor(namespace) + " (matching " + targetMethod.name(Reflection.Namespace.MCP) + ")");
                                break;
                        }

                        MethodTransformContext ctx = new MethodTransformContext(method, namespace, writerFlags);
                        transform.accept(ctx);
                        writerFlags = ctx.writerFlags;
                        workDone = true;
                    }
                }
            }

            if (!workDone) return classData;
            ClassWriter writer = new ClassWriter(writerFlags) {
                @Override
                protected String getCommonSuperClass(String type1, String type2) {
                    try {
                        return super.getCommonSuperClass(type1, type2);
                    } catch (Throwable t) {
                        return "java/lang/Object";
                    }
                }
            };
            classNode.accept(writer);
            return writer.toByteArray();
        }
    }

    /**
     * Allows builder-style declarative definition of transformations.
     */
    public static class MethodTransformContext {
        public final MethodNode method;
        public final Reflection.Namespace environment;
        public int writerFlags;

        public MethodTransformContext(MethodNode method, Reflection.Namespace environment, int writerFlags) {
            this.method = method;
            this.environment = environment;
            this.writerFlags = writerFlags;
        }

        public void applyWriterFlags(int... flagValue) {
            for (int flag : flagValue) writerFlags = writerFlags | flag;
        }

        public void makePublic() {
            method.access = (method.access | Opcodes.ACC_PUBLIC) & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED);
        }

        public AbstractInsnNode find(AbstractInsnNode start, Predicate<AbstractInsnNode> predicate) {
            AbstractInsnNode current = start;
            while (current != null && !predicate.test(current)) current = current.getNext();
            return current;
        }

        public AbstractInsnNode find(Predicate<AbstractInsnNode> predicate) {
            return find(method.instructions.getFirst(), predicate);
        }

        public AbstractInsnNode find(final int opcode) {
            return find(method.instructions.getFirst(), opcode);
        }

        public AbstractInsnNode find(AbstractInsnNode start, final int opcode) {
            return find(start, new Predicate<AbstractInsnNode>() {
                @Override
                public boolean test(AbstractInsnNode insn) {
                    return insn.getOpcode() == opcode;
                }
            });
        }

        public InstructionList insertAfter(AbstractInsnNode self, Consumer<InstructionList> init) {
            InstructionList list = new InstructionList(environment);
            init.accept(list);
            for (int i = list.list.size() - 1; i >= 0; i--) {
                method.instructions.insert(self, list.list.get(i));
            }
            return list;
        }

        public InstructionList insertBefore(AbstractInsnNode self, Consumer<InstructionList> init) {
            InstructionList list = new InstructionList(environment);
            AbstractInsnNode insertBeforeNode = self;
            init.accept(list);
            for (AbstractInsnNode insn : list.list) {
                method.instructions.insertBefore(insertBeforeNode, insn);
            }
            return list;
        }

        public InstructionList replace(final AbstractInsnNode self, Consumer<InstructionList> init) {
            InstructionList list = insertAfter(self, init);
            method.instructions.remove(self);
            return list;
        }

        /** Remove all instructions between the given two (inclusive). */
        public void remove(Utils.Pair<AbstractInsnNode, AbstractInsnNode> self) {
            AbstractInsnNode current = self.first;
            while (current != null && current != self.second) {
                AbstractInsnNode next = current.getNext();
                method.instructions.remove(current);
                current = next;
            }
            if (current != null) method.instructions.remove(current);
        }

        public void replace(Utils.Pair<AbstractInsnNode, AbstractInsnNode> self, Consumer<InstructionList> init) {
            AbstractInsnNode beforeInsn = self.first.getPrevious();
            remove(self);
            insertAfter(beforeInsn, init);
        }

        /** Replace the whole method body. Used for coremod patches that would otherwise be Mixins. */
        public void replaceBody(Consumer<InstructionList> init) {
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            if (method.localVariables != null) method.localVariables.clear();
            InstructionList list = new InstructionList(environment);
            init.accept(list);
            for (AbstractInsnNode insn : list.list) {
                method.instructions.add(insn);
            }
        }

        public Predicate<AbstractInsnNode> varinsn(final int opcode, final int idx) {
            return new Predicate<AbstractInsnNode>() {
                @Override
                public boolean test(AbstractInsnNode insn) {
                    return insn.getOpcode() == opcode && insn instanceof VarInsnNode && ((VarInsnNode) insn).var == idx;
                }
            };
        }

        public Predicate<AbstractInsnNode> invokeName(final String name) {
            return new Predicate<AbstractInsnNode>() {
                @Override
                public boolean test(AbstractInsnNode insn) {
                    return insn instanceof MethodInsnNode && name.equals(((MethodInsnNode) insn).name);
                }
            };
        }

        public Predicate<AbstractInsnNode> invokeRef(final Reflection.MethodRef ref) {
            return new Predicate<AbstractInsnNode>() {
                @Override
                public boolean test(AbstractInsnNode insn) {
                    if (!(insn instanceof MethodInsnNode)) return false;
                    MethodInsnNode methodInsn = (MethodInsnNode) insn;
                    return methodInsn.name.equals(ref.name(environment))
                        && methodInsn.owner.equals(ref.parentClass.name.replace(".", "/"));
                }
            };
        }
    }

    /**
     * Allows builder-style declarative definition of instruction lists.
     */
    public static class InstructionList {
        public final Reflection.Namespace environment;
        public final List<AbstractInsnNode> list = new ArrayList<AbstractInsnNode>();

        public InstructionList(Reflection.Namespace environment) {
            this.environment = environment;
        }

        public boolean insn(int opcode) {
            return list.add(new InsnNode(opcode));
        }

        public boolean pop() {
            return insn(Opcodes.POP);
        }

        public boolean areturn() {
            return insn(Opcodes.ARETURN);
        }

        public boolean ireturn() {
            return insn(Opcodes.IRETURN);
        }

        public boolean ret() {
            return insn(Opcodes.RETURN);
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
                target.parentClass.name.replace(".", "/"),
                target.name(environment),
                target.asmDescriptor(environment),
                isInterface
            ));
        }

        public boolean getField(Reflection.FieldRef target) {
            return list.add(new FieldInsnNode(
                Opcodes.GETFIELD,
                target.parentClass.name.replace(".", "/"),
                target.name(environment),
                target.asmDescriptor(environment)
            ));
        }
    }
}
