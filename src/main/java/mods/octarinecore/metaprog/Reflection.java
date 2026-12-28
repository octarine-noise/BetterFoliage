package mods.octarinecore.metaprog;

import mods.octarinecore.Utils;
import net.minecraft.launchwrapper.Launch;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

public final class Reflection {

    private Reflection() {}

    /** Get a Java class with the given name. */
    public static Class<?> getJavaClass(final String name) {
        ClassLoader[] loaders = new ClassLoader[] {
            Launch.classLoader,
            Thread.currentThread().getContextClassLoader(),
            Reflection.class.getClassLoader()
        };
        for (final ClassLoader loader : loaders) {
            if (loader == null) continue;
            Class<?> found = Utils.tryDefault(null, new Callable<Class<?>>() {
                @Override
                public Class<?> call() throws Exception {
                    return Class.forName(name, false, loader);
                }
            });
            if (found != null) return found;
        }
        return Utils.tryDefault(null, new Callable<Class<?>>() {
            @Override
            public Class<?> call() throws Exception {
                return Class.forName(name, false, Reflection.class.getClassLoader());
            }
        });
    }

    /** Get the field with the given name and type using reflection. */
    @SuppressWarnings("unchecked")
    public static <T> T reflectField(final Object self, final String field) {
        Field f = Utils.tryDefault(null, new Callable<Field>() {
            @Override
            public Field call() throws Exception {
                return self.getClass().getDeclaredField(field);
            }
        });
        if (f == null) return null;
        try {
            f.setAccessible(true);
            return (T) f.get(self);
        } catch (Throwable e) {
            return null;
        }
    }

    /** Get the static field with the given name and type using reflection. */
    @SuppressWarnings("unchecked")
    public static <T> T reflectStaticField(final Class<?> self, final String field) {
        Field f = Utils.tryDefault(null, new Callable<Field>() {
            @Override
            public Field call() throws Exception {
                return self.getDeclaredField(field);
            }
        });
        if (f == null) return null;
        try {
            f.setAccessible(true);
            return (T) f.get(null);
        } catch (Throwable e) {
            return null;
        }
    }

    /**
     * Get all nested singleton objects of this instance with reflection.
     *
     * @return Pairs of (name, instance)
     */
    public static List<Utils.Pair<String, Object>> reflectNestedObjects(Object self) {
        List<Utils.Pair<String, Object>> result = new ArrayList<Utils.Pair<String, Object>>();
        for (Class<?> nested : self.getClass().getDeclaredClasses()) {
            Utils.Pair<String, Object> pair = Utils.tryDefault(null, new NestedLookup(nested));
            if (pair != null) result.add(pair);
        }
        return result;
    }

    private static final class NestedLookup implements Callable<Utils.Pair<String, Object>> {
        private final Class<?> nested;

        NestedLookup(Class<?> nested) {
            this.nested = nested;
        }

        @Override
        public Utils.Pair<String, Object> call() throws Exception {
            String[] parts = nested.getName().split("\\$");
            Object instance;
            try {
                instance = nested.getField("INSTANCE").get(null);
            } catch (NoSuchFieldException e) {
                instance = nested.getDeclaredConstructor().newInstance();
            }
            return Utils.Pair.of(parts[1], instance);
        }
    }

    /**
     * Get all fields of this instance that match (or subclass) any of the given classes.
     *
     * @param types classes to look for
     * @return Pairs of (field name, instance)
     */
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
            try {
                field.setAccessible(true);
                Object value = field.get(self);
                if (value != null) result.add(Utils.Pair.of(field.getName(), value));
            } catch (Throwable ignored) {
            }
        }
        return result;
    }

    public enum Namespace { MCP, SRG }

    public static abstract class Resolvable<T> {
        public abstract T resolve();

        private T element;
        private boolean resolved;

        public T getElement() {
            if (!resolved) {
                element = resolve();
                resolved = true;
            }
            return element;
        }
    }

    /** Return true if all given elements are found. */
    public static boolean allAvailable(Resolvable<?>... codeElement) {
        if (codeElement == null) return false;
        for (Resolvable<?> element : codeElement) {
            if (element == null || element.getElement() == null) return false;
        }
        return true;
    }

    /**
     * Reference to a class.
     */
    public static class ClassRef extends Resolvable<Class<?>> {
        public final String name;

        public static final ClassRef int_ = new ClassRefPrimitive("I", Integer.TYPE);
        public static final ClassRef long_ = new ClassRefPrimitive("J", Long.TYPE);
        public static final ClassRef float_ = new ClassRefPrimitive("F", Float.TYPE);
        public static final ClassRef boolean_ = new ClassRefPrimitive("Z", Boolean.TYPE);
        public static final ClassRef void_ = new ClassRefPrimitive("V", null);

        public ClassRef(String name) {
            this.name = name;
        }

        public String asmDescriptor(Namespace namespace) {
            return "L" + name.replace(".", "/") + ";";
        }

        @Override
        public Class<?> resolve() {
            return getJavaClass(name);
        }

        public boolean isInstance(Object obj) {
            Class<?> clazz = getElement();
            return clazz != null && clazz.isInstance(obj);
        }
    }

    /**
     * Reference to a primitive type.
     */
    public static class ClassRefPrimitive extends ClassRef {
        public final Class<?> clazz;

        public ClassRefPrimitive(String name, Class<?> clazz) {
            super(name);
            this.clazz = clazz;
        }

        @Override
        public String asmDescriptor(Namespace namespace) {
            return name;
        }

        @Override
        public Class<?> resolve() {
            return clazz;
        }
    }

    public static class ClassRefArray extends ClassRef {
        public ClassRefArray(String name) {
            super(name);
        }

        @Override
        public String asmDescriptor(Namespace namespace) {
            return "[" + super.asmDescriptor(namespace);
        }

        @Override
        public Class<?> resolve() {
            return getJavaClass("[L" + name + ";");
        }
    }

    public static ClassRefArray array(ClassRef self) {
        return new ClassRefArray(self.name);
    }

    /**
     * Reference to a method.
     */
    public static class MethodRef extends Resolvable<Method> {
        public final ClassRef parentClass;
        public final String mcpName;
        public final String srgName;
        public final ClassRef returnType;
        public final ClassRef[] argTypes;

        public MethodRef(ClassRef parentClass, String mcpName, String srgName, ClassRef returnType, ClassRef... argTypes) {
            this.parentClass = parentClass;
            this.mcpName = mcpName;
            this.srgName = srgName;
            this.returnType = returnType;
            this.argTypes = argTypes;
        }

        public MethodRef(ClassRef parentClass, String mcpName, ClassRef returnType, ClassRef... argTypes) {
            this(parentClass, mcpName, mcpName, returnType, argTypes);
        }

        public String name(Namespace namespace) {
            return namespace == Namespace.SRG ? srgName : mcpName;
        }

        public String asmDescriptor(Namespace namespace) {
            StringBuilder sb = new StringBuilder("(");
            for (ClassRef arg : argTypes) sb.append(arg.asmDescriptor(namespace));
            sb.append(")").append(returnType.asmDescriptor(namespace));
            return sb.toString();
        }

        @Override
        public Method resolve() {
            if (parentClass.getElement() == null) return null;
            for (ClassRef arg : argTypes) {
                if (arg.getElement() == null) return null;
            }
            Class<?>[] args = new Class<?>[argTypes.length];
            for (int i = 0; i < argTypes.length; i++) args[i] = argTypes[i].getElement();
            for (final String methodName : new String[] { srgName, mcpName }) {
                Method method = Utils.tryDefault(null, new Callable<Method>() {
                    @Override
                    public Method call() throws Exception {
                        return parentClass.getElement().getDeclaredMethod(methodName, args);
                    }
                });
                if (method != null) {
                    method.setAccessible(true);
                    return method;
                }
            }
            return null;
        }

        /** Invoke this method using reflection. */
        public Object invoke(Object receiver, Object... args) {
            Method method = getElement();
            if (method == null) return null;
            try {
                return method.invoke(receiver, args);
            } catch (Throwable e) {
                return null;
            }
        }

        /** Invoke this static method using reflection. */
        public Object invokeStatic(Object... args) {
            return invoke(null, args);
        }
    }

    /**
     * Reference to a field.
     */
    public static class FieldRef extends Resolvable<Field> {
        public final ClassRef parentClass;
        public final String mcpName;
        public final String srgName;
        public final ClassRef type;

        public FieldRef(ClassRef parentClass, String mcpName, String srgName, ClassRef type) {
            this.parentClass = parentClass;
            this.mcpName = mcpName;
            this.srgName = srgName;
            this.type = type;
        }

        public FieldRef(ClassRef parentClass, String mcpName, ClassRef type) {
            this(parentClass, mcpName, mcpName, type);
        }

        public String name(Namespace namespace) {
            return namespace == Namespace.SRG ? srgName : mcpName;
        }

        public String asmDescriptor(Namespace namespace) {
            return type.asmDescriptor(namespace);
        }

        @Override
        public Field resolve() {
            if (parentClass.getElement() == null) return null;
            for (final String fieldName : new String[] { srgName, mcpName }) {
                Field field = Utils.tryDefault(null, new Callable<Field>() {
                    @Override
                    public Field call() throws Exception {
                        return parentClass.getElement().getDeclaredField(fieldName);
                    }
                });
                if (field != null) {
                    field.setAccessible(true);
                    return field;
                }
            }
            return null;
        }

        /** Get this field using reflection. */
        public Object get(Object receiver) {
            Field field = getElement();
            if (field == null) return null;
            try {
                return field.get(receiver);
            } catch (Throwable e) {
                return null;
            }
        }

        /** Get this static field using reflection. */
        public Object getStatic() {
            return get(null);
        }

        public void set(Object receiver, Object obj) {
            Field field = getElement();
            if (field == null) return;
            try {
                field.set(receiver, obj);
            } catch (Throwable ignored) {
            }
        }
    }
}
