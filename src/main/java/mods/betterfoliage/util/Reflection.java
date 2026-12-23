package mods.betterfoliage.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
public final class Reflection {

    private Reflection() {}

    public enum Namespace {
        MCP,
        SRG
    }

    public static Class<?> getJavaClass(String name) {
        return Misc.tryDefault(null, () -> Class.forName(name));
    }

    public static <T> T reflectField(Object target, String field, Class<T> type) {
        Field f = Misc.tryDefault(null, () -> target.getClass().getDeclaredField(field));
        if (f == null) {
            return null;
        }
        f.setAccessible(true);
        try {
            return type.cast(f.get(target));
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    public static <T> T reflectStaticField(Class<?> clazz, String field, Class<T> type) {
        Field f = Misc.tryDefault(null, () -> clazz.getDeclaredField(field));
        if (f == null) {
            return null;
        }
        f.setAccessible(true);
        try {
            return type.cast(f.get(null));
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    public static List<Collections.Pair<String, Object>> reflectNestedObjects(Object target) {
        Class<?>[] declared = target.getClass().getDeclaredClasses();
        ArrayList<Collections.Pair<String, Object>> result = new ArrayList<>();
        for (Class<?> cls : declared) {
            Collections.Pair<String, Object> pair = Misc.tryDefault(null, () -> {
                String simpleName = cls.getName().split("\\$")[1];
                Object instance = cls.getField("INSTANCE").get(null);
                return Collections.Pair.of(simpleName, instance);
            });
            if (pair != null) {
                result.add(pair);
            }
        }
        return result;
    }

    public static List<Collections.Pair<String, Object>> reflectFieldsOfType(Object target, Class<?>... types) {
        ArrayList<Collections.Pair<String, Object>> result = new ArrayList<>();
        for (Field field : target.getClass().getDeclaredFields()) {
            boolean matches = false;
            for (Class<?> type : types) {
                if (type.isAssignableFrom(field.getType())) {
                    matches = true;
                    break;
                }
            }
            if (!matches) {
                continue;
            }
            field.setAccessible(true);
            result.add(Collections.Pair.of(field.getName(), getFieldValue(field, target)));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static <T> List<Collections.Pair<String, T>> reflectFields(Object target, Class<T> type) {
        ArrayList<Collections.Pair<String, T>> result = new ArrayList<>();
        for (Field field : target.getClass().getDeclaredFields()) {
            if (!type.isAssignableFrom(field.getType())) {
                continue;
            }
            field.setAccessible(true);
            result.add(Collections.Pair.of(field.getName(), (T) getFieldValue(field, target)));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static <T> List<Collections.Pair<String, T>> reflectDelegates(Object target, Class<T> type) {
        ArrayList<Collections.Pair<String, T>> result = new ArrayList<>();
        for (Field field : target.getClass().getDeclaredFields()) {
            if (!type.isAssignableFrom(field.getType()) || !field.getName().contains("$")) {
                continue;
            }
            field.setAccessible(true);
            String name = field.getName().split("\\$")[0];
            result.add(Collections.Pair.of(name, (T) getFieldValue(field, target)));
        }
        return result;
    }

    private static Object getFieldValue(Field field, Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean allAvailable(Resolvable<?>... codeElements) {
        for (Resolvable<?> element : codeElements) {
            if (element.getElement() == null) {
                return false;
            }
        }
        return true;
    }

    public static boolean isInstance(Object target, ClassRef<?> cls) {
        return cls.isInstance(target);
    }

    public static <T> T get(Object target, FieldRef<T> field) {
        return field.get(target);
    }

    public static <T> void set(Object target, FieldRef<T> field, T value) {
        field.set(target, value);
    }

    public static <T> ReflectionCallable<T> get(Object target, MethodRef<T> methodRef) {
        return new ReflectionCallable<T>() {
            @Override
            public T invoke(Object... args) {
                return methodRef.invoke(target, args);
            }
        };
    }

    public interface ReflectionCallable<T> {
        T invoke(Object... args);
    }

    public abstract static class Resolvable<T> {
        private T element;
        private boolean resolved;

        public abstract T resolve();

        public T getElement() {
            if (!resolved) {
                element = resolve();
                resolved = true;
            }
            return element;
        }
    }

    public static class ClassRef<T> extends Resolvable<Class<T>> {
        public final String name;

        public static final ClassRefPrimitive<Integer> INT = new ClassRefPrimitive<>("I", Integer.TYPE);
        public static final ClassRefPrimitive<Long> LONG = new ClassRefPrimitive<>("J", Long.TYPE);
        public static final ClassRefPrimitive<Float> FLOAT = new ClassRefPrimitive<>("F", Float.TYPE);
        public static final ClassRefPrimitive<Boolean> BOOLEAN = new ClassRefPrimitive<>("Z", Boolean.TYPE);
        public static final ClassRefPrimitive<Void> VOID = new ClassRefPrimitive<>("V", Void.class);

        public ClassRef(String name) {
            this.name = name;
        }

        public String asmDescriptor(Namespace namespace) {
            return "L" + name.replace('.', '/') + ";";
        }

        @Override
        @SuppressWarnings("unchecked")
        public Class<T> resolve() {
            return (Class<T>) getJavaClass(name);
        }

        public boolean isInstance(Object obj) {
            Class<T> clazz = getElement();
            return clazz != null && clazz.isInstance(obj);
        }
    }

    public static final class ClassRefPrimitive<T> extends ClassRef<T> {
        public final Class<T> clazz;

        public ClassRefPrimitive(String name, Class<T> clazz) {
            super(name);
            this.clazz = clazz;
        }

        @Override
        public String asmDescriptor(Namespace namespace) {
            return name;
        }

        @Override
        public Class<T> resolve() {
            return clazz;
        }
    }

    public static class MethodRef<T> extends Resolvable<Method> {
        public final ClassRef<?> parentClass;
        public final String mcpName;
        public final String srgName;
        public final ClassRef<T> returnType;
        public final ClassRef<?>[] argTypes;

        public MethodRef(ClassRef<?> parentClass, String mcpName, String srgName, ClassRef<T> returnType, ClassRef<?>... argTypes) {
            this.parentClass = parentClass;
            this.mcpName = mcpName;
            this.srgName = srgName;
            this.returnType = returnType;
            this.argTypes = argTypes;
        }

        public MethodRef(ClassRef<?> parentClass, String mcpName, ClassRef<T> returnType, ClassRef<?>... argTypes) {
            this(parentClass, mcpName, mcpName, returnType, argTypes);
        }

        public String name(Namespace namespace) {
            return namespace == Namespace.SRG ? srgName : mcpName;
        }

        public String asmDescriptor(Namespace namespace) {
            StringBuilder args = new StringBuilder();
            for (ClassRef<?> argType : argTypes) {
                args.append(argType.asmDescriptor(namespace));
            }
            return "(" + args + ")" + returnType.asmDescriptor(namespace);
        }

        @Override
        public Method resolve() {
            if (parentClass.getElement() == null) {
                return null;
            }
            for (ClassRef<?> argType : argTypes) {
                if (argType.getElement() == null) {
                    return null;
                }
            }
            Class<?>[] args = new Class<?>[argTypes.length];
            for (int i = 0; i < argTypes.length; i++) {
                args[i] = argTypes[i].getElement();
            }
            String[] names = new String[]{srgName, mcpName};
            for (String methodName : names) {
                Method method = Misc.tryDefault(null, () -> parentClass.getElement().getDeclaredMethod(methodName, args));
                if (method != null) {
                    method.setAccessible(true);
                    return method;
                }
            }
            return null;
        }

        @SuppressWarnings("unchecked")
        public T invoke(Object receiver, Object... args) {
            Method method = getElement();
            if (method == null) {
                return null;
            }
            try {
                return (T) method.invoke(receiver, args);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }

        public Object invokeStatic(Object... args) {
            return invoke(null, args);
        }
    }

    public static class FieldRef<T> extends Resolvable<Field> {
        public final ClassRef<?> parentClass;
        public final String mcpName;
        public final String srgName;
        public final ClassRef<T> type;

        public FieldRef(ClassRef<?> parentClass, String mcpName, String srgName, ClassRef<T> type) {
            this.parentClass = parentClass;
            this.mcpName = mcpName;
            this.srgName = srgName;
            this.type = type;
        }

        public FieldRef(ClassRef<?> parentClass, String mcpName, ClassRef<T> type) {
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
            if (parentClass.getElement() == null) {
                return null;
            }
            String[] names = new String[]{srgName, mcpName};
            for (String fieldName : names) {
                Field field = Misc.tryDefault(null, () -> parentClass.getElement().getDeclaredField(fieldName));
                if (field != null) {
                    field.setAccessible(true);
                    return field;
                }
            }
            return null;
        }

        @SuppressWarnings("unchecked")
        public T get(Object receiver) {
            Field field = getElement();
            if (field == null) {
                return null;
            }
            try {
                return (T) field.get(receiver);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        public T getStatic() {
            return get(null);
        }

        public void set(Object receiver, Object obj) {
            Field field = getElement();
            if (field == null) {
                return;
            }
            try {
                field.set(receiver, obj);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
    }
}