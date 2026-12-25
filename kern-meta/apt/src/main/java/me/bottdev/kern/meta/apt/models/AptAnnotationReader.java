package me.bottdev.kern.meta.apt.models;

import me.bottdev.kern.meta.core.exceptions.DeferException;
import me.bottdev.kern.meta.core.models.AnnotationModel;
import me.bottdev.kern.meta.core.models.AnnotationValueModel;
import me.bottdev.kern.meta.core.models.TypeRef;

import javax.lang.model.element.*;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.SimpleAnnotationValueVisitor14;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AptAnnotationReader {

    /// Reads an annotation with its explicitly written values.
    ///
    /// @throws DeferException if the annotation refers to a type that is not resolved yet
    public static AnnotationModel read(AnnotationMirror mirror) {
        if (mirror.getAnnotationType().getKind() == TypeKind.ERROR) throw new DeferException(
                "Annotation " + mirror.getAnnotationType() + " is not resolved yet. Probably, it was not generated in this round.");

        TypeElement annotationType = (TypeElement) mirror.getAnnotationType().asElement();

        Map<String, AnnotationValueModel> values = new LinkedHashMap<>();
        mirror.getElementValues().forEach((method, value) ->
                values.put(method.getSimpleName().toString(), readValue(method.getReturnType(), value)));

        return new AptAnnotationModel(
                TypeRef.of(annotationType.getQualifiedName().toString()),
                values
        );
    }

    /// Reads the value of an annotation attribute.
    ///
    /// @param type declared type of the attribute
    /// @throws DeferException if the value refers to a type that is not resolved yet
    public static AnnotationValueModel readValue(TypeMirror type, AnnotationValue value) {
        return value.accept(VALUE_VISITOR, type);
    }

    /// Checks if the attribute holds classes. The compiler replaces an unresolved class with a string there.
    private static boolean holdsClasses(TypeMirror type) {
        if (type instanceof ArrayType array) return holdsClasses(array.getComponentType());
        return type instanceof DeclaredType declared
                && declared.asElement() instanceof TypeElement element
                && element.getQualifiedName().contentEquals("java.lang.Class");
    }

    private static final AnnotationValueVisitor<AnnotationValueModel, TypeMirror> VALUE_VISITOR =
            new SimpleAnnotationValueVisitor14<>() {

        @Override
        public AnnotationValueModel visitString(String s, TypeMirror type) {
            if (holdsClasses(type)) throw new DeferException(
                    "Class in an annotation is not resolved yet. Probably, it was not generated in this round.");
            return new AnnotationValueModel.OfString(s);
        }

        @Override
        public AnnotationValueModel visitType(TypeMirror t, TypeMirror type) {
            return new AnnotationValueModel.OfType(TypeRefReader.read(t));
        }

        @Override
        public AnnotationValueModel visitEnumConstant(VariableElement c, TypeMirror type) {
            TypeElement enumType = (TypeElement) c.getEnclosingElement();
            return new AnnotationValueModel.OfEnumConstant(
                    TypeRef.of(enumType.getQualifiedName().toString()),
                    c.getSimpleName().toString());
        }

        @Override
        public AnnotationValueModel visitAnnotation(AnnotationMirror a, TypeMirror type) {
            return new AnnotationValueModel.OfAnnotation(read(a));
        }

        @Override
        public AnnotationValueModel visitArray(List<? extends AnnotationValue> vals, TypeMirror type) {
            return new AnnotationValueModel.OfArray(vals.stream().map(v -> v.accept(this, type)).toList());
        }

        @Override
        protected AnnotationValueModel defaultAction(Object o, TypeMirror type) {
            return new AnnotationValueModel.OfPrimitive(o);
        }
    };
}