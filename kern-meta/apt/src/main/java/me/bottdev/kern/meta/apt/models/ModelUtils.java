package me.bottdev.kern.meta.apt.models;

import me.bottdev.kern.meta.apt.models.variable.AptAnnotationElementModel;
import me.bottdev.kern.meta.apt.models.variable.AptEnumConstantModel;
import me.bottdev.kern.meta.apt.models.variable.AptRecordComponentModel;
import me.bottdev.kern.meta.core.exceptions.DeferException;
import me.bottdev.kern.meta.core.models.*;
import me.bottdev.kern.meta.core.models.Modifier;
import me.bottdev.kern.meta.core.models.variable.EnumConstantModel;
import me.bottdev.kern.meta.core.models.variable.RecordComponentModel;

import javax.lang.model.element.*;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.util.ElementFilter;
import java.lang.annotation.Inherited;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class ModelUtils {

    public static String readPackageName(TypeElement typeElement) {
        Element enclosing = typeElement.getEnclosingElement();

        while (enclosing != null && enclosing.getKind() != ElementKind.PACKAGE) {
            enclosing = enclosing.getEnclosingElement();
        }
        if (enclosing instanceof PackageElement packageElement) {
            return packageElement.getQualifiedName().toString();
        }
        int lastDot = typeElement.getQualifiedName().toString().lastIndexOf('.');
        return lastDot > 0 ? typeElement.getQualifiedName().toString().substring(0, lastDot) : "";

    }

    /// Returns a key that identifies the element among all elements of the same kind.
    /// Unlike the element itself, it stays the same in every processing round.
    ///
    /// Type parameter bounds are included, because overloads may differ only in them.
    ///
    /// @throws DeferException if the signature refers to a type that is not resolved yet
    public static String readKey(Element element) {
        return switch (element) {
            case QualifiedNameable qualified -> qualified.getQualifiedName().toString();
            case ExecutableElement executable -> {
                String bounds = executable.getTypeParameters().stream()
                        .map(parameter -> parameter + " extends " + parameter.getBounds().stream()
                                .map(TypeRefReader::describe)
                                .collect(Collectors.joining("&")))
                        .collect(Collectors.joining(",", "<", ">"));
                String parameters = executable.getParameters().stream()
                        .map(parameter -> TypeRefReader.describe(parameter.asType()))
                        .collect(Collectors.joining(",", "(", ")"));
                yield readKey(executable.getEnclosingElement()) + "#"
                        + (executable.getTypeParameters().isEmpty() ? "" : bounds)
                        + executable.getSimpleName() + parameters;
            }
            default -> readKey(element.getEnclosingElement()) + "#" + element.getSimpleName();
        };
    }

    /// Reads the annotations of the element, including those a class gets from its superclasses
    /// through [Inherited].
    public static List<AnnotationModel> readAnnotations(Element element) {
        Map<Element, AnnotationMirror> mirrors = new LinkedHashMap<>();
        element.getAnnotationMirrors().forEach(mirror -> mirrors.put(mirror.getAnnotationType().asElement(), mirror));

        Element current = element;
        while (current instanceof TypeElement type && type.getSuperclass() instanceof DeclaredType superclass) {
            current = superclass.asElement();
            for (AnnotationMirror mirror : current.getAnnotationMirrors()) {
                Element annotationType = mirror.getAnnotationType().asElement();
                if (annotationType.getAnnotation(Inherited.class) != null) mirrors.putIfAbsent(annotationType, mirror);
            }
        }

        return mirrors.values().stream()
                .map(AptAnnotationReader::read)
                .toList();
    }

    public static Set<Modifier> readModifiers(Element element) {
        return element.getModifiers().stream()
                .map(modifier -> new Modifier(modifier.name()))
                .collect(Collectors.toUnmodifiableSet());
    }

    public static List<TypeParameterModel> readTypeParameters(Parameterizable element) {
        return element.getTypeParameters().stream().map(ModelUtils::readTypeParameter).toList();
    }

    public static TypeParameterModel readTypeParameter(TypeParameterElement element) {
        return new AptTypeParameterModel(
                new AptElementHandle(element),
                element.getSimpleName().toString(),
                readKey(element.getGenericElement()),
                readAnnotations(element),
                element.getBounds().stream().map(TypeRefReader::read).toList()
        );
    }

    public static List<RecordComponentModel> readRecordComponents(TypeElement recordType) {
        return recordType.getRecordComponents().stream().map(ModelUtils::readRecordComponent).toList();
    }

    public static RecordComponentModel readRecordComponent(RecordComponentElement element) {
        return new AptRecordComponentModel(
                new AptElementHandle(element),
                element.getSimpleName().toString(),
                readKey(element.getEnclosingElement()),
                readModifiers(element),
                readAnnotations(element),
                TypeRefReader.read(element.asType())
        );
    }

    public static List<EnumConstantModel> readEnumConstants(TypeElement enumType) {
        return enumType.getEnclosedElements().stream()
                .filter(element -> element.getKind() == ElementKind.ENUM_CONSTANT)
                .map(element -> readEnumConstant((VariableElement) element))
                .toList();
    }

    public static EnumConstantModel readEnumConstant(VariableElement element) {
        return new AptEnumConstantModel(
                new AptElementHandle(element),
                element.getSimpleName().toString(),
                readKey(element.getEnclosingElement()),
                readModifiers(element),
                readAnnotations(element),
                TypeRefReader.read(element.asType())
        );
    }

    public static List<AnnotationElementModel> readAnnotationElements(TypeElement annotationType) {
        return ElementFilter.methodsIn(annotationType.getEnclosedElements()).stream()
                .map(ModelUtils::readAnnotationElement)
                .toList();
    }

    public static AnnotationElementModel readAnnotationElement(ExecutableElement element) {
        return new AptAnnotationElementModel(
                new AptElementHandle(element),
                element.getSimpleName().toString(),
                readKey(element.getEnclosingElement()),
                readAnnotations(element),
                TypeRefReader.read(element.getReturnType()),
                Optional.ofNullable(element.getDefaultValue())
                        .map(value -> AptAnnotationReader.readValue(element.getReturnType(), value))
        );
    }

}
