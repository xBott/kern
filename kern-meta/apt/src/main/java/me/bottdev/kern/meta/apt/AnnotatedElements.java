package me.bottdev.kern.meta.apt;

import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.*;
import javax.lang.model.util.ElementScanner14;
import javax.lang.model.util.Elements;
import java.lang.annotation.Annotation;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/// Finds annotated elements in the source types and packages of all rounds, not only of the current one.
///
/// While a type is missing, the compiler may leave out members that refer to it, and shows
/// them only after the type is generated. Such members never appear in [RoundEnvironment],
/// because their class belongs to an earlier round.
final class AnnotatedElements {

    private final Set<String> sourceTypes = new LinkedHashSet<>();
    private final Set<String> sourcePackages = new LinkedHashSet<>();

    /// Remembers the source types and packages of the round.
    void addRound(RoundEnvironment roundEnv) {
        for (Element root : roundEnv.getRootElements()) {
            if (root instanceof TypeElement type) sourceTypes.add(type.getQualifiedName().toString());
            if (root instanceof PackageElement pack) sourcePackages.add(pack.getQualifiedName().toString());
        }
    }

    /// Returns the annotated elements as they are in the current round.
    Set<Element> find(Class<? extends Annotation> annotationType, RoundEnvironment roundEnv, Elements elements) {

        Set<Element> found = new LinkedHashSet<>(roundEnv.getElementsAnnotatedWith(annotationType));

        ElementScanner14<Void, Void> scanner = new ElementScanner14<>() {
            @Override
            public Void scan(Element element, Void unused) {
                if (isAnnotated(element, annotationType, elements)) found.add(element);
                return super.scan(element, unused);
            }
        };

        for (String name : sourceTypes) {
            TypeElement type = elements.getTypeElement(name);
            if (type != null) scanner.scan(type, null);
        }

        for (String name : sourcePackages) {
            PackageElement pack = elements.getPackageElement(name);
            if (pack != null && isAnnotated(pack, annotationType, elements)) found.add(pack);
        }

        return found;
    }

    /// Returns all elements that got the annotation from the same place in the source code.
    ///
    /// The compiler copies an annotation of a record component to its field, accessor
    /// and constructor parameter. For any other element, the result is only the element itself.
    static List<Element> findCopies(Element element, Class<? extends Annotation> annotationType, Elements elements) {

        Element owner = element.getEnclosingElement();
        if (owner instanceof ExecutableElement executable && element.getKind() == ElementKind.PARAMETER) {
            if (!elements.isCanonicalConstructor(executable)) return List.of(element);
            owner = executable.getEnclosingElement();
        }
        if (!(owner instanceof TypeElement type) || type.getKind() != ElementKind.RECORD) return List.of(element);

        List<Element> copies = type.getRecordComponents().stream()
                .filter(component -> component.getSimpleName().equals(element.getSimpleName()))
                .flatMap(component -> Stream.concat(
                        Stream.of(component, component.getAccessor()),
                        type.getEnclosedElements().stream().flatMap(member -> copiesIn(member, component, elements))
                ))
                .filter(copy -> isAnnotated(copy, annotationType, elements))
                .toList();

        return copies.contains(element) ? copies : List.of(element);
    }

    private static Stream<? extends Element> copiesIn(Element member, RecordComponentElement component, Elements elements) {
        Stream<? extends Element> candidates = switch (member) {
            case VariableElement field -> Stream.of(field);
            case ExecutableElement executable when elements.isCanonicalConstructor(executable) ->
                    executable.getParameters().stream();
            default -> Stream.empty();
        };
        return candidates.filter(candidate -> candidate.getSimpleName().equals(component.getSimpleName()));
    }

    private static boolean isAnnotated(Element element, Class<? extends Annotation> annotationType, Elements elements) {
        return elements.getAllAnnotationMirrors(element).stream()
                .anyMatch(mirror -> mirror.getAnnotationType().asElement() instanceof TypeElement type
                        && type.getQualifiedName().contentEquals(annotationType.getCanonicalName()));
    }

}
