package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.core.configuration.ProcessorConfigurationBuilder;
import me.bottdev.kern.meta.core.models.ModelKind;
import me.bottdev.kern.meta.core.models.TypeRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.TypeElement;
import javax.tools.*;
import java.io.IOException;
import java.io.Writer;
import java.net.URI;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiConsumer;

import static org.assertj.core.api.Assertions.assertThat;

public class AbstractMetaProcessorTest {

    public @interface Marker {}

    public @interface TypeHolder {
        Class<?> value() default Object.class;
        Class<?>[] many() default {};
    }

    /// Processor that also generates `generated.Late` in the first round if `generateLate` is set.
    private static final class TestProcessor extends AbstractMetaProcessor {

        private final BiConsumer<TestProcessor, ProcessorConfigurationBuilder> configuration;
        private final List<String> seen = new ArrayList<>();
        private boolean generateLate;

        private TestProcessor(BiConsumer<TestProcessor, ProcessorConfigurationBuilder> configuration) {
            this.configuration = configuration;
        }

        @Override
        protected void configure(ProcessorConfigurationBuilder builder) {
            configuration.accept(this, builder);
        }

        @Override
        public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
            boolean claimed = super.process(annotations, roundEnv);
            if (generateLate) {
                generateLate = false;
                try (Writer writer = filer().createSourceFile("generated.Late").openWriter()) {
                    writer.write("package generated; public class Late {}");
                } catch (IOException ex) {
                    throw new IllegalStateException(ex);
                }
            }
            return claimed;
        }

    }

    private record Compilation(boolean success, List<String> errors) {}

    @TempDir
    private Path output;

    private Compilation compile(TestProcessor processor, String source) {

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///test/Sample.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return """
                        package test;
                        import me.bottdev.kern.meta.apt.AbstractMetaProcessorTest.*;
                        """ + source;
            }
        };

        JavaCompiler.CompilationTask task = compiler.getTask(
                null, null, diagnostics,
                List.of("-classpath", System.getProperty("java.class.path"), "-d", output.toString()),
                null, List.of(file)
        );
        task.setProcessors(List.of(processor));

        boolean success = task.call();
        List<String> errors = diagnostics.getDiagnostics().stream()
                .filter(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR)
                .map(diagnostic -> diagnostic.getMessage(Locale.ROOT))
                .toList();

        return new Compilation(success, errors);
    }

    @Test
    void methodsWithSameName_areAllProcessed() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.METHOD, Marker.class)
                .run(method -> self.seen.add(method.simpleName() + method.parameters().stream()
                        .map(parameter -> parameter.type().qualifiedName()).toList())));

        Compilation compilation = compile(processor, """
                class Sample {
                    @Marker void run() {}
                    @Marker void run(int value) {}
                    @Marker void run(String value) {}
                    @Marker <T extends Number> void run(T value) {}
                    @Marker <T extends Runnable> void run(T value) {}
                }
                class Other { @Marker void run() {} }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder(
                "run[]", "run[int]", "run[java.lang.String]", "run[T]", "run[T]", "run[]");

    }

    @Test
    void constructorsFieldsAndParameters_withSameName_areAllProcessed() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CONSTRUCTOR, Marker.class)
                    .run(constructor -> self.seen.add("constructor " + constructor.parameters().size()));
            builder.select(ModelKind.FIELD, Marker.class)
                    .run(field -> self.seen.add("field " + field.type().qualifiedName()));
            builder.select(ModelKind.PARAMETER, Marker.class)
                    .run(parameter -> self.seen.add("parameter " + parameter.type().qualifiedName()));
        });

        Compilation compilation = compile(processor, """
                class Sample {
                    @Marker int value;
                    @Marker Sample() {}
                    @Marker Sample(@Marker long value) {}
                    void run(@Marker short value) {}
                }
                class Other { @Marker byte value; }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder(
                "constructor 0", "constructor 1", "field int", "field byte", "parameter long", "parameter short");

    }

    @Test
    void sameElement_inSeveralPipelines_sharesModel() {

        List<Object> models = new ArrayList<>();
        TestProcessor processor = new TestProcessor((_, builder) -> {
            builder.select(ModelKind.METHOD, Marker.class).run(models::add);
            builder.select(ModelKind.METHOD, Marker.class).run(models::add);
        });

        compile(processor, "class Sample { @Marker void run() {} }");

        assertThat(models).hasSize(2);
        assertThat(models.getFirst()).isSameAs(models.getLast());

    }

    @Test
    void annotationOnUnsupportedKind_isReportedOnce_asCompileError() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class).run(model -> self.seen.add(model.simpleName()));
            builder.select(ModelKind.CLASS, Marker.class).run(model -> self.seen.add(model.simpleName()));
            builder.afterAll().run(() -> self.seen.add("afterAll"));
        });

        Compilation compilation = compile(processor, "@Marker interface Sample {}");

        assertThat(compilation.success()).isFalse();
        assertThat(compilation.errors()).singleElement().asString().contains("@Marker", "interface", "Expected: class");
        assertThat(processor.seen).isEmpty();

    }

    @Test
    void annotationOnSeveralKinds_goesToMatchingPipelines() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class).run(model -> self.seen.add("class " + model.simpleName()));
            builder.select(ModelKind.INTERFACE, Marker.class).run(model -> self.seen.add("interface " + model.simpleName()));
        });

        Compilation compilation = compile(processor, "@Marker class Sample {} @Marker interface Other {}");

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("class Sample", "interface Other");

    }

    @Test
    void primitiveAndArrayClasses_inAnnotation_areRead() {

        List<Class<?>> classes = new ArrayList<>();
        TestProcessor processor = new TestProcessor((_, builder) -> builder.select(ModelKind.CLASS, TypeHolder.class)
                .run(model -> {
                    TypeHolder holder = model.annotation(TypeHolder.class).orElseThrow();
                    classes.add(holder.value());
                    classes.addAll(List.of(holder.many()));
                }));

        Compilation compilation = compile(processor, """
                @TypeHolder(value = int.class, many = {void.class, int[][].class, String[].class, String.class})
                class Sample {}
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(classes).containsExactly(int.class, void.class, int[][].class, String[].class, String.class);

    }

    @Test
    void typeGeneratedLater_isProcessedInNextRound_once() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class)
                    .run(model -> self.seen.add(model.simpleName() + " " + model.superType().map(TypeRef::qualifiedName).orElse("")));
            builder.select(ModelKind.METHOD, Marker.class)
                    .run(method -> self.seen.add(method.simpleName() + " " + method.returnType().qualifiedName()));
        });
        processor.generateLate = true;

        Compilation compilation = compile(processor, """
                @Marker class Sample extends generated.Late {
                    @Marker generated.Late late() { return null; }
                    @Marker void ready() {}
                }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("Sample generated.Late", "late generated.Late", "ready void");

    }

    @Test
    void overloadsWithImportedTypeGeneratedLater_areProcessedInNextRound() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.METHOD, Marker.class)
                .run(method -> self.seen.add(method.signature())));
        processor.generateLate = true;

        Compilation compilation = compile(processor, """
                import generated.Late;
                class Sample {
                    @Marker void run(Late value) {}
                    @Marker void run(Late value, int other) {}
                    @Marker void run(int value) {}
                }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder(
                "test.Sample#run(int)", "test.Sample#run(generated.Late)", "test.Sample#run(generated.Late,int)");

    }

    @Test
    void parameterNextToTypeGeneratedLater_isProcessedOnce() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.PARAMETER, Marker.class)
                .run(parameter -> self.seen.add(parameter.owner())));
        processor.generateLate = true;

        Compilation compilation = compile(processor, """
                import generated.Late;
                class Sample { void run(@Marker int value, Late other) {} }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactly("test.Sample#run(int,generated.Late)");

    }

    @Test
    void overloadBeforeTypeGeneratedLater_isProcessedOnce() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.METHOD, Marker.class)
                .run(method -> self.seen.add(method.signature())));
        processor.generateLate = true;

        Compilation compilation = compile(processor, """
                import generated.Late;
                class Sample {
                    @Marker void run(int value) {}
                    @Marker void run(Late value) {}
                }
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactlyInAnyOrder("test.Sample#run(int)", "test.Sample#run(generated.Late)");

    }

    @Test
    void typeGeneratedLater_inAnnotationValue_isProcessedInNextRound() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, TypeHolder.class)
                .run(model -> self.seen.add(model.annotations().getFirst().values().toString())));
        processor.generateLate = true;

        Compilation compilation = compile(processor, """
                @TypeHolder(value = generated.Late.class, many = {String.class, generated.Late.class}) class Sample {}
                """);

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).singleElement().asString().contains("generated.Late").doesNotContain("error");

    }

    @Test
    void typeThatNeverAppears_isReported_asCompileError() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class).run(model -> self.seen.add(model.simpleName()));
            builder.afterAll().run(() -> self.seen.add("afterAll"));
        });

        Compilation compilation = compile(processor, "@Marker class Sample extends Missing {}");

        assertThat(compilation.success()).isFalse();
        assertThat(compilation.errors()).anySatisfy(error -> assertThat(error).contains("Missing", "not resolved"));
        assertThat(processor.seen).isEmpty();

    }

}
