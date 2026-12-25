package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.core.configuration.ProcessorConfigurationBuilder;
import org.junit.jupiter.api.io.TempDir;

import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.TypeElement;
import javax.tools.*;
import java.io.IOException;
import java.io.Writer;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.net.URI;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiConsumer;

/// Runs the compiler with processors on sources of the package `test`.
public abstract class CompilerTest {

    public @interface Marker {}

    @Inherited
    public @interface InheritedMarker {}

    @Target(ElementType.TYPE_PARAMETER)
    public @interface ParameterMarker {}

    @Target(ElementType.TYPE_USE)
    public @interface UseMarker {}

    @Retention(RetentionPolicy.RUNTIME)
    public @interface TypeHolder {
        Class<?> value() default Object.class;
        Class<?>[] many() default {};
    }

    /// Processor that also generates `generated.Late` in the first round if `generateLate` is set.
    static final class TestProcessor extends AbstractMetaProcessor {

        private final BiConsumer<TestProcessor, ProcessorConfigurationBuilder> configuration;
        final List<String> seen = new ArrayList<>();
        boolean generateLate;
        String lateSource = "package generated; public class Late {}";

        TestProcessor(BiConsumer<TestProcessor, ProcessorConfigurationBuilder> configuration) {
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
                    writer.write(lateSource);
                } catch (IOException ex) {
                    throw new IllegalStateException(ex);
                }
            }
            return claimed;
        }

    }

    record Compilation(boolean success, List<Diagnostic<? extends JavaFileObject>> diagnostics) {

        List<String> errors() {
            return messages(Diagnostic.Kind.ERROR);
        }

        List<String> messages(Diagnostic.Kind kind) {
            return diagnostics.stream()
                    .filter(diagnostic -> diagnostic.getKind() == kind)
                    .map(diagnostic -> diagnostic.getMessage(Locale.ROOT))
                    .toList();
        }

    }

    @TempDir
    Path output;

    /// Compiles one source file. Its first line in diagnostics is the third one.
    Compilation compile(Processor processor, String source) {
        return compile(List.of(processor), Map.of("Sample", """
                package test;
                import me.bottdev.kern.meta.apt.CompilerTest.*;
                """ + source));
    }

    /// Compiles the sources, given by file name without extension.
    Compilation compile(List<Processor> processors, Map<String, String> sources) {

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();

        JavaCompiler.CompilationTask task = compiler.getTask(
                null, null, diagnostics,
                List.of("-classpath", System.getProperty("java.class.path"), "-d", output.toString()),
                null, sources.entrySet().stream().map(CompilerTest::sourceFile).toList()
        );
        task.setProcessors(processors);

        return new Compilation(task.call(), diagnostics.getDiagnostics());
    }

    private static JavaFileObject sourceFile(Map.Entry<String, String> source) {
        URI uri = URI.create("string:///test/" + source.getKey() + ".java");
        return new SimpleJavaFileObject(uri, JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return source.getValue();
            }
        };
    }

}
