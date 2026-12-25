package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.core.models.Model;
import me.bottdev.kern.meta.core.models.ModelKind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnnotationReadingTest extends CompilerTest {

    @TypeHolder(value = String.class, many = {int.class, Map.Entry.class})
    private static final class Annotated {}

    @Test
    void nestedClasses_inAnnotation_areRead() {

        List<Class<?>> classes = new ArrayList<>();
        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.CLASS, TypeHolder.class)
                .run(model -> {
                    TypeHolder holder = model.annotation(TypeHolder.class).orElseThrow();
                    classes.add(holder.value());
                    classes.addAll(List.of(holder.many()));
                }));

        compile(processor, """
                @TypeHolder(value = java.util.Map.Entry.class, many = {java.util.Map.Entry[].class, Marker.class})
                class Sample {}
                """);

        assertThat(classes).containsExactly(Map.Entry.class, Map.Entry[].class, Marker.class);

    }

    @Test
    void classFromSources_isNotAvailable_withClearMessage() {

        List<TypeHolder> holders = new ArrayList<>();
        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.CLASS, TypeHolder.class)
                .run(model -> holders.add(model.annotation(TypeHolder.class).orElseThrow())));

        compile(processor, "@TypeHolder(Sample.class) class Sample {}");

        assertThatThrownBy(() -> holders.getFirst().value())
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("test.Sample")
                .hasMessageContaining("not available");
        assertThat(holders.getFirst()).isEqualTo(holders.getFirst()).hasSameHashCodeAs(holders.getFirst());

    }

    @Test
    void annotations_areComparedByValues() {

        List<TypeHolder> holders = new ArrayList<>();
        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.CLASS, TypeHolder.class)
                .run(model -> holders.add(model.annotation(TypeHolder.class).orElseThrow())));

        compile(processor, """
                @TypeHolder(value = String.class, many = {int.class, java.util.Map.Entry.class}) class Sample {}
                @TypeHolder(many = {int.class, java.util.Map.Entry.class}, value = String.class) class Same {}
                @TypeHolder class Default {}
                @TypeHolder(Object.class) class ExplicitDefault {}
                """);

        TypeHolder real = Annotated.class.getAnnotation(TypeHolder.class);
        assertThat(holders).hasSize(4);
        assertThat(holders.get(0)).isEqualTo(holders.get(1)).hasSameHashCodeAs(holders.get(1));
        assertThat(holders.get(0)).isEqualTo(real).hasSameHashCodeAs(real);
        assertThat(real).isEqualTo(holders.get(0));
        assertThat(holders.get(2)).isEqualTo(holders.get(3)).hasSameHashCodeAs(holders.get(3));
        assertThat(holders.get(0)).isNotEqualTo(holders.get(2)).isNotEqualTo(null).isNotEqualTo("text");

    }

    @Test
    void inheritedAnnotation_isProcessedOnSubclass() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, InheritedMarker.class)
                .run(model -> self.seen.add(model.simpleName() + " " + model.annotations().size())));

        Compilation compilation = compile(processor, """
                @InheritedMarker @Marker class Base {}
                class Sample extends Base {}
                @InheritedMarker class Repeated extends Base {}
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("Base 2", "Sample 1", "Repeated 1");

    }

    @Test
    void annotationGeneratedLater_isReadInNextRound() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, Marker.class)
                .run(model -> self.seen.add(annotationNames(model))));
        processor.generateLate = true;
        processor.lateSource = "package generated; public @interface Late { int value(); }";

        Compilation compilation = compile(processor, "@Marker @generated.Late(1) class Sample {}");

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).singleElement().asString().contains("generated.Late", "value=");

    }

    private static String annotationNames(Model model) {
        return model.annotations().stream()
                .map(annotation -> annotation.type().qualifiedName() + annotation.values())
                .toList().toString();
    }

}
