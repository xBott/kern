package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.core.models.ModelKind;
import me.bottdev.kern.meta.core.models.TypeRef;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TypeReadingTest extends CompilerTest {

    @Test
    void wildcardWithTypeGeneratedLater_isReadInNextRound() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.FIELD, Marker.class)
                .run(field -> self.seen.add(field.type().typeArguments().getFirst().qualifiedName())));
        processor.generateLate = true;

        Compilation compilation = compile(processor, """
                import generated.Late;
                import java.util.List;
                class Sample {
                    @Marker List<? extends Late> upper;
                    @Marker List<? super Late> lower;
                    @Marker List<? extends List<Late>> nested;
                    @Marker List<?> any;
                }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder(
                "? extends generated.Late", "? super generated.Late", "? extends java.util.List<generated.Late>", "?");

    }

    @Test
    void typeAnnotations_areNotPartOfNames() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.METHOD, Marker.class)
                .run(method -> {
                    self.seen.add(method.signature());
                    self.seen.add(method.returnType().qualifiedName());
                    method.parameters().forEach(parameter -> self.seen.add(parameter.type().qualifiedName()));
                }));

        Compilation compilation = compile(processor, """
                class Sample { @Marker <T> @UseMarker int run(@UseMarker long a, @UseMarker T b, @UseMarker String c) { return 0; } }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactly(
                "test.Sample#<T extends java.lang.Object>run(long,T,java.lang.String)", "int", "long", "T", "java.lang.String");

    }

    @Test
    void genericArray_keepsTypeArguments() {

        List<TypeRef> types = new ArrayList<>();
        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.METHOD, Marker.class)
                .run(method -> {
                    self.seen.add(method.signature());
                    method.parameters().forEach(parameter -> types.add(parameter.type()));
                }));

        compile(processor, "class Sample { @Marker void run(java.util.List<String>[] a, int[]... b) {} }");

        assertThat(types).containsExactly(
                TypeRef.of("java.util.List[]", List.of(TypeRef.of("java.lang.String"))), TypeRef.of("int[][]"));
        assertThat(processor.seen).containsExactly("test.Sample#run(java.util.List<java.lang.String>[],int[][])");

    }

}
