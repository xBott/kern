package me.bottdev.kern.meta.apt.models;

import me.bottdev.kern.meta.core.exceptions.DeferException;
import me.bottdev.kern.meta.core.models.TypeRef;

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.*;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class TypeRefReader {

    /// Reads a type without its type annotations.
    ///
    /// @throws DeferException if the type refers to a type that is not resolved yet
    public static TypeRef read(TypeMirror mirror) {
        return switch (mirror.getKind()) {
            case DECLARED -> readDeclared((DeclaredType) mirror);
            case ARRAY -> readArray((ArrayType) mirror);
            case TYPEVAR -> TypeRef.of(((TypeVariable) mirror).asElement().getSimpleName().toString());
            case WILDCARD -> readWildcard((WildcardType) mirror);
            case BOOLEAN, BYTE, SHORT, INT, LONG, CHAR, FLOAT, DOUBLE, VOID ->
                    TypeRef.of(mirror.getKind().name().toLowerCase(Locale.ROOT));
            case ERROR -> throw new DeferException(
                    "Type " + mirror + " is not resolved yet. Probably, it was not generated in this round.");
            default -> TypeRef.of(mirror.toString());
        };
    }

    /// Returns the type as it is written in the source code, with qualified names,
    /// for example `java.util.List<java.lang.String>[]`.
    ///
    /// @throws DeferException if the type refers to a type that is not resolved yet
    static String describe(TypeMirror mirror) {
        return describe(read(mirror));
    }

    private static String describe(TypeRef type) {
        if (type.typeArguments().isEmpty()) return type.qualifiedName();
        String arguments = type.typeArguments().stream()
                .map(TypeRefReader::describe)
                .collect(Collectors.joining(",", "<", ">"));
        String name = type.qualifiedName().replace("[]", "");
        return name + arguments + type.qualifiedName().substring(name.length());
    }

    private static TypeRef readDeclared(DeclaredType declared) {
        TypeElement element = (TypeElement) declared.asElement();
        List<TypeRef> typeArgs = declared.getTypeArguments().stream().map(TypeRefReader::read).toList();
        return TypeRef.of(element.getQualifiedName().toString(), typeArgs);
    }

    private static TypeRef readArray(ArrayType array) {
        TypeRef component = read(array.getComponentType());
        return TypeRef.of(component.qualifiedName() + "[]", component.typeArguments());
    }

    private static TypeRef readWildcard(WildcardType wildcard) {
        if (wildcard.getExtendsBound() != null) return TypeRef.of("? extends " + describe(wildcard.getExtendsBound()));
        if (wildcard.getSuperBound() != null) return TypeRef.of("? super " + describe(wildcard.getSuperBound()));
        return TypeRef.of("?");
    }

}
