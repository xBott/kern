package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.core.MessageType;
import me.bottdev.kern.meta.core.models.ModelKind;
import me.bottdev.kern.meta.core.models.TypeRef;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ModelKindTest extends CompilerTest {

    @Test
    void enumConstants_withSameName_areAllProcessed() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.ENUM_CONSTANT, Marker.class)
                .run(constant -> self.seen.add(constant.type().qualifiedName() + " " + constant.simpleName())));

        Compilation compilation = compile(processor, "enum Sample { @Marker A, B, @Marker C } enum Other { @Marker A }");

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("test.Sample A", "test.Sample C", "test.Other A");

    }

    @Test
    void recordComponents_withSameName_areAllProcessed() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.RECORD_COMPONENT, Marker.class)
                .run(component -> self.seen.add(component.simpleName() + " " + component.type().qualifiedName())));

        Compilation compilation = compile(processor, "record Sample(@Marker int a) {} record Other(@Marker long a, int b) {}");

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("a int", "a long");

    }

    @Test
    void recordComponent_inFieldPipeline_isProcessedAsField() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.FIELD, Marker.class)
                .run(field -> self.seen.add(field.simpleName())));

        Compilation compilation = compile(processor, "record Sample(@Marker int a) {}");

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactly("a");

    }

    @Test
    void recordComponent_withoutMatchingPipeline_isReportedOnce() {

        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.CLASS, Marker.class).finish());

        Compilation compilation = compile(processor, "record Sample(@Marker int a) {}");

        assertThat(compilation.errors()).singleElement().asString().contains("record component", "Expected: class");

    }

    @Test
    void typeParameters_withSameName_areAllProcessed() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.TYPE_PARAMETER, ParameterMarker.class)
                .run(parameter -> self.seen.add(parameter.simpleName() + " " + parameter.bounds().stream()
                        .map(TypeRef::qualifiedName).toList())));

        Compilation compilation = compile(processor, """
                class Sample<@ParameterMarker T> { <@ParameterMarker T extends Number> void run() {} }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("T [java.lang.Object]", "T [java.lang.Number]");

    }

    @Test
    void annotationElements_withSameName_areAllProcessed() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.ANNOTATION_ELEMENT, Marker.class)
                .run(element -> self.seen.add(element.simpleName() + " " + element.defaultValue().isPresent())));

        Compilation compilation = compile(processor, """
                @interface Sample { @Marker int value() default 1; }
                @interface Other { @Marker int value(); }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("value true", "value false");

    }

    @Test
    void package_isProcessed() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.PACKAGE, Marker.class)
                .run(model -> self.seen.add(model.qualifiedName())));

        Compilation compilation = compile(List.of(processor), Map.of(
                "package-info", "@me.bottdev.kern.meta.apt.CompilerTest.Marker package test;"));

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactly("test");

    }

    @Test
    void package_withTypeGeneratedLater_isProcessedInNextRound() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.PACKAGE, TypeHolder.class)
                .run(model -> self.seen.add(model.qualifiedName())));
        processor.generateLate = true;

        Compilation compilation = compile(List.of(processor), Map.of(
                "package-info", "@me.bottdev.kern.meta.apt.CompilerTest.TypeHolder(generated.Late.class) package test;"));

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactly("test");

    }

    @Test
    void annotationOnMember_withoutMatchingPipeline_isReported() {

        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.CLASS, Marker.class).finish());

        Compilation compilation = compile(processor, "enum Sample { @Marker A }");

        assertThat(compilation.errors()).singleElement().asString().contains("enum constant", "Expected: class");

    }

    @Test
    void constructorParameterOfRecord_isReported_ifNotCopied() {

        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.RECORD_COMPONENT, Marker.class).finish());

        Compilation compilation = compile(processor, """
                record Sample(int a) {
                    Sample(@Marker int a, int b) { this(a); }
                }
                """);

        assertThat(compilation.errors()).singleElement().asString().contains("parameter a", "Expected: record component");

    }

    @Test
    void module_isReported() {

        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.CLASS, Deprecated.class).finish());

        Compilation compilation = compile(List.of(processor), Map.of("module-info", "@Deprecated module sample {}"));

        assertThat(compilation.errors()).singleElement().asString().contains("module sample", "Expected: class");

    }

    @Test
    void messagesOnMembers_pointToMembers() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.ENUM, Marker.class).run(model -> model.constants().forEach(constant ->
                    self.context().logger().message(MessageType.ERROR, constant.simpleName(), constant)));
            builder.select(ModelKind.ANNOTATION_TYPE, Marker.class).run(model -> model.elements().forEach(element ->
                    self.context().logger().message(MessageType.ERROR, element.simpleName(), element)));
        });

        Compilation compilation = compile(processor, """
                @Marker enum Sample {
                    A,
                    B
                }
                @Marker @interface Other {
                    int value();
                }
                """);

        assertThat(compilation.diagnostics())
                .extracting(diagnostic -> diagnostic.getMessage(null) + " " + diagnostic.getLineNumber())
                .containsExactlyInAnyOrder("A 4", "B 5", "value 8");

    }

}
