package mods.octarinecore.metaprog;

import mods.octarinecore.Utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static mods.octarinecore.Utils.tryDefault;
import static mods.octarinecore.metaprog.Reflection.Namespace.MCP;
import static mods.octarinecore.metaprog.Reflection.Namespace.OBF;
import static mods.octarinecore.metaprog.Reflection.Namespace.SRG;

public final class Reflection {
    private Reflection() {}

    public static Class<?> getJavaClass(String name) {
        return tryDefault(null, () -> {
            try {
                return Class.forName(name);
            } catch (ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static <T> T reflectField(Object self, String field) {
        return tryDefault(null, () -> {
            try {
                Field f = self.getClass().getDeclaredField(field);
                f.setAccessible(true);
                @SuppressWarnings("unchecked")
                T value = (T) f.get(self);
                return value;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static <T> T reflectStaticField(Class<?> self, String field) {
        return tryDefault(null, () -> {
            try {
                Field f = self.getDeclaredField(field);
                f.setAccessible(true);
                @SuppressWarnings("unchecked")
                T value = (T) f.get(null);
                return value;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static List<Utils.Pair<String, Object>> reflectNestedObjects(Object self) {
        List<Utils.Pair<String, Object>> result = new ArrayList<Utils.Pair<String, Object>>();
        Class<?>[] nestedClasses = self.getClass().getDeclaredClasses();
        for (int i = nestedClasses.length - 1; i >= 0; i--) {
            Class<?> nested = nestedClasses[i];
            Utils.Pair<String, Object> pair = tryDefault(null, () -> {
                try {
                    String[] parts = nested.getName().split("\\$");
                    Object instance = nested.getField("INSTANCE").get(null);
                    return new Utils.Pair<String, Object>(parts[1], instance);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            if (pair != null) result.add(pair);
        }
        return result;
    }

    public static List<Utils.Pair<String, Object>> reflectFieldsOfType(Object self, Class<?>... types) {
        List<Utils.Pair<String, Object>> result = new ArrayList<Utils.Pair<String, Object>>();
        for (Field field : self.getClass().getDeclaredFields()) {
            boolean match = false;
            for (Class<?> type : types) {
                if (type.isAssignableFrom(field.getType())) {
                    match = true;
                    break;
                }
            }
            if (!match) continue;
            Utils.Pair<String, Object> pair = tryDefault(null, () -> {
                try {
                    field.setAccessible(true);
                    return new Utils.Pair<String, Object>(field.getName(), field.get(self));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            if (pair != null) result.add(pair);
        }
        return result;
    }

    public static boolean allAvailable(Resolvable<?>... codeElement) {
        for (Resolvable<?> element : codeElement) {
            if (element.element() == null) return false;
        }
        return true;
    }

    public enum Namespace { OBF, SRG, MCP }

    public static abstract class Resolvable<T> {
        public abstract T resolve();

        private T cached;
        private boolean resolved;

        public T element() {
            if (!resolved) {
                cached = resolve();
                resolved = true;
            }
            return cached;
        }
    }

    public static class ClassRef extends Resolvable<Class<?>> {
        public final String mcpName;
        public final String obfName;

        public static final ClassRefPrimitive int_ = new ClassRefPrimitive("I", Integer.TYPE);
        public static final ClassRefPrimitive float_ = new ClassRefPrimitive("F", Float.TYPE);
        public static final ClassRefPrimitive boolean_ = new ClassRefPrimitive("Z", Boolean.TYPE);
        public static final ClassRefPrimitive void_ = new ClassRefPrimitive("V", null);

        public ClassRef(String mcpName, String obfName) {
            this.mcpName = mcpName;
            this.obfName = obfName;
        }

        public ClassRef(String mcpName) {
            this(mcpName, mcpName);
        }

        public String name(Namespace namespace) {
            return namespace == Namespace.OBF ? obfName : mcpName;
        }

        public String asmDescriptor(Namespace namespace) {
            return "L" + name(namespace).replace(".", "/") + ";";
        }

        @Override
        public Class<?> resolve() {
            Class<?> mcp = getJavaClass(mcpName);
            if (mcp != null) return mcp;
            return getJavaClass(obfName);
        }
    }

    public static class ClassRefPrimitive extends ClassRef {
        public final Class<?> clazz;

        public ClassRefPrimitive(String name, Class<?> clazz) {
            super(name);
            this.clazz = clazz;
        }

        @Override
        public String asmDescriptor(Namespace namespace) {
            return mcpName;
        }

        @Override
        public Class<?> resolve() {
            return clazz;
        }
    }

    public static class MethodRef extends Resolvable<Method> {
        public final ClassRef parentClass;
        public final String mcpName;
        public final String srgName;
        public final String obfName;
        public final ClassRef returnType;
        public final ClassRef[] argTypes;

        public MethodRef(ClassRef parentClass, String mcpName, String srgName, String obfName, ClassRef returnType, ClassRef... argTypes) {
            this.parentClass = parentClass;
            this.mcpName = mcpName;
            this.srgName = srgName;
            this.obfName = obfName;
            this.returnType = returnType;
            this.argTypes = argTypes;
        }

        public MethodRef(ClassRef parentClass, String mcpName, ClassRef returnType, ClassRef... argTypes) {
            this(parentClass, mcpName, mcpName, mcpName, returnType, argTypes);
        }

        public String name(Namespace namespace) {
            switch (namespace) {
                case OBF: return obfName;
                case SRG: return srgName;
                default: return mcpName;
            }
        }

        public String asmDescriptor(Namespace namespace) {
            StringBuilder sb = new StringBuilder("(");
            for (ClassRef arg : argTypes) {
                sb.append(arg.asmDescriptor(namespace));
            }
            sb.append(")").append(returnType.asmDescriptor(namespace));
            return sb.toString();
        }

        @Override
        public Method resolve() {
            if (parentClass.element() == null) return null;
            for (ClassRef arg : argTypes) {
                if (arg.element() == null) return null;
            }
            Class<?>[] args = new Class<?>[argTypes.length];
            for (int i = 0; i < argTypes.length; i++) {
                args[i] = argTypes[i].element();
            }
            Method method = tryDefault(null, () -> {
                try {
                    return parentClass.element().getDeclaredMethod(srgName, args);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            if (method == null) {
                method = tryDefault(null, () -> {
                    try {
                        return parentClass.element().getDeclaredMethod(mcpName, args);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
            }
            if (method != null) method.setAccessible(true);
            return method;
        }

        public Object invoke(Object receiver, Object... args) {
            Method method = element();
            if (method == null) return null;
            try {
                return method.invoke(receiver, args);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        public Object invokeStatic(Object... args) {
            return invoke(null, args);
        }
    }

    public static class FieldRef extends Resolvable<Field> {
        public final ClassRef parentClass;
        public final String mcpName;
        public final String srgName;
        public final String obfName;
        public final ClassRef type;

        public FieldRef(ClassRef parentClass, String mcpName, String srgName, String obfName, ClassRef type) {
            this.parentClass = parentClass;
            this.mcpName = mcpName;
            this.srgName = srgName;
            this.obfName = obfName;
            this.type = type;
        }

        public FieldRef(ClassRef parentClass, String mcpName, ClassRef type) {
            this(parentClass, mcpName, mcpName, mcpName, type);
        }

        public String name(Namespace namespace) {
            switch (namespace) {
                case OBF: return obfName;
                case SRG: return srgName;
                default: return mcpName;
            }
        }

        public String asmDescriptor(Namespace namespace) {
            return type.asmDescriptor(namespace);
        }

        @Override
        public Field resolve() {
            if (parentClass.element() == null) return null;
            Field field = tryDefault(null, () -> {
                try {
                    return parentClass.element().getDeclaredField(srgName);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            if (field == null) {
                field = tryDefault(null, () -> {
                    try {
                        return parentClass.element().getDeclaredField(mcpName);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
            }
            if (field != null) field.setAccessible(true);
            return field;
        }

        public Object get(Object receiver) {
            Field field = element();
            if (field == null) return null;
            try {
                return field.get(receiver);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        public Object getStatic() {
            return get(null);
        }
    }
}
