package me.bottdev.kern.meta.core.models;

import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

public final class AnnotationProxyFactory {

    /// Creates an instance of the annotation type with the values of the model.
    ///
    /// Reading a class that is not compiled yet throws [UnsupportedOperationException].
    /// Such classes are available only in [AnnotationModel#values()].
    public static <A extends Annotation> A create(Class<A> type, AnnotationModel model) {
        return type.cast(
                Proxy.newProxyInstance(
                    type.getClassLoader(),
                    new Class<?>[]{type},
                    new Handler(type, model)
                )
        );
    }

    /// Implements the methods of an annotation as [Annotation] describes them.
    private record Handler(Class<? extends Annotation> type, AnnotationModel model) implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            if (method.getParameterCount() == 1) return isEqualTo(args[0]);
            return switch (method.getName()) {
                case "annotationType" -> type;
                case "toString" -> describe();
                case "hashCode" -> hash();
                default -> read(method);
            };
        }

        private Object read(Method method) {
            AnnotationValueModel value = model.values().get(method.getName());
            if (value != null) return unwrap(value, method.getReturnType(), type.getClassLoader());

            Object defaultValue = method.getDefaultValue();
            if (defaultValue == null) {
                throw new IllegalStateException("No value and no default for " + method.getName()
                        + " in " + type.getCanonicalName());
            }
            return defaultValue;
        }

        /// Returns the value, or its model if the value refers to a class that is not compiled yet.
        private Object readComparable(Method method) {
            try {
                return read(method);
            } catch (UnsupportedOperationException ex) {
                return model.values().get(method.getName());
            }
        }

        private boolean isEqualTo(Object other) {
            if (!type.isInstance(other)) return false;

            Handler otherHandler = Proxy.isProxyClass(other.getClass())
                    && Proxy.getInvocationHandler(other) instanceof Handler handler ? handler : null;

            for (Method method : type.getDeclaredMethods()) {
                Object otherValue;
                try {
                    method.trySetAccessible();
                    otherValue = otherHandler != null ? otherHandler.readComparable(method) : method.invoke(other);
                } catch (ReflectiveOperationException ex) {
                    return false;
                }
                if (!Objects.deepEquals(readComparable(method), otherValue)) return false;
            }
            return true;
        }

        private int hash() {
            int hash = 0;
            for (Method method : type.getDeclaredMethods()) {
                // The hash of a one-element array is 31 plus the hash of the element.
                int valueHash = Arrays.deepHashCode(new Object[]{readComparable(method)}) - 31;
                hash += (127 * method.getName().hashCode()) ^ valueHash;
            }
            return hash;
        }

        private String describe() {
            return Arrays.stream(type.getDeclaredMethods())
                    .map(method -> {
                        String value = Arrays.deepToString(new Object[]{readComparable(method)});
                        return method.getName() + "=" + value.substring(1, value.length() - 1);
                    })
                    .sorted()
                    .collect(Collectors.joining(", ", "@" + type.getCanonicalName() + "(", ")"));
        }

    }

    @SuppressWarnings("unchecked")
    private static Object unwrap(AnnotationValueModel value, Class<?> targetType, ClassLoader loader) {
        return switch (value) {
            case AnnotationValueModel.OfPrimitive p -> p.value();
            case AnnotationValueModel.OfString s -> s.value();
            case AnnotationValueModel.OfType t -> resolveClass(t.value(), loader);
            case AnnotationValueModel.OfEnumConstant e -> Enum.valueOf(
                    (Class<? extends Enum>) targetType, e.constantName());
            case AnnotationValueModel.OfAnnotation a ->
                    create((Class<? extends Annotation>) targetType, a.value());
            case AnnotationValueModel.OfArray arr -> unwrapArray(arr, targetType, loader);
        };
    }

    private static Class<?> resolveClass(TypeRef ref, ClassLoader loader) {
        String name = ref.qualifiedName();
        if (name.endsWith("[]")) {
            return resolveClass(TypeRef.of(name.substring(0, name.length() - 2)), loader).arrayType();
        }

        Class<?> primitive = Class.forPrimitiveName(name);
        if (primitive != null) return primitive;

        // A nested class is written as Outer.Inner in the model, but its real name is Outer$Inner.
        String binaryName = name;
        while (true) {
            try {
                return Class.forName(binaryName, false, loader);
            } catch (ClassNotFoundException ex) {
                int lastDot = binaryName.lastIndexOf('.');
                if (lastDot < 0) throw new UnsupportedOperationException(
                        "Class " + name + " is not available during annotation processing, because it is not compiled yet. "
                                + "Read it from AnnotationModel.values() instead.", ex);
                binaryName = binaryName.substring(0, lastDot) + "$" + binaryName.substring(lastDot + 1);
            }
        }
    }

    private static Object unwrapArray(AnnotationValueModel.OfArray arr, Class<?> targetType, ClassLoader loader) {
        Class<?> componentType = targetType.getComponentType();
        Object array = Array.newInstance(componentType, arr.values().size());
        for (int i = 0; i < arr.values().size(); i++) {
            Array.set(array, i, unwrap(arr.values().get(i), componentType, loader));
        }
        return array;
    }
}