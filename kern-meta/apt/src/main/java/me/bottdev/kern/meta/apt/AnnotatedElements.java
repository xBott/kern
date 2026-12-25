package me.bottdev.kern.meta.apt;

import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementScanner14;
import javax.lang.model.util.Elements;
import java.lang.annotation.Annotation;
import java.util.LinkedHashSet;
import java.util.Set;

/// Finds annotated elements in the source types of all rounds, not only of the current one.
///
/// While a type is missing, the compiler may leave out members that refer to it, and shows
/// them only after the type is generated. Such members never appear in [RoundEnvironment],
/// because their class belongs to an earlier round.
final class AnnotatedElements {

    private final Set<String> sourceTypes = new LinkedHashSet<>();

    /// Remembers the source types of the round.
    void addRound(RoundEnvironment roundEnv) {
        for (Element root : roundEnv.getRootElements()) {
            if (root instanceof TypeElement type) sourceTypes.add(type.getQualifiedName().toString());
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

        return found;
    }

    private static boolean isAnnotated(Element element, Class<? extends Annotation> annotationType, Elements elements) {
        return elements.getAllAnnotationMirrors(element).stream()
                .anyMatch(mirror -> mirror.getAnnotationType().asElement() instanceof TypeElement type
                        && type.getQualifiedName().contentEquals(annotationType.getCanonicalName()));
    }

}
