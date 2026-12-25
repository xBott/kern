package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.core.FileWriter;
import me.bottdev.kern.meta.core.exceptions.MetaFileOpenException;
import me.bottdev.kern.meta.core.exceptions.MetaFileWriteException;
import me.bottdev.kern.meta.core.models.ModelKind;
import me.bottdev.kern.meta.core.models.type.ClassModel;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AptFileWriterTest extends CompilerTest {

    private static void write(FileWriter writer, String... values) {
        try (writer) {
            writer.open();
            for (String value : values) writer.write(value);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void generateCopy(TestProcessor processor, ClassModel model, String body) {
        String name = model.simpleName() + "Copy";
        FileWriter writer = processor.context().fileFactory().createSourceWriter("test." + name, model);
        write(writer, "package test; ", body.replace("NAME", name));
    }

    @Test
    void generatedSource_isCompiled_andProcessedInNextRound() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, Marker.class)
                .run(model -> {
                    self.seen.add(model.qualifiedName());
                    if (model.simpleName().equals("Sample")) generateCopy(
                            self, model, "@me.bottdev.kern.meta.apt.CompilerTest.Marker public class NAME {}");
                }));

        Compilation compilation = compile(processor, "@Marker class Sample { Object copy() { return new SampleCopy(); } }");

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactly("test.Sample", "test.SampleCopy");
        assertThat(output.resolve("test/SampleCopy.class")).exists();

    }

    @Test
    void sourceGeneratedAtTheEnd_isCompiled() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class).finish();
            builder.afterAll().run(() -> write(
                    self.context().fileFactory().createSourceWriter("test.Last"), "package test; class Last {}"));
        });

        Compilation compilation = compile(processor, "@Marker class Sample {}");

        assertThat(compilation.errors()).isEmpty();
        assertThat(output.resolve("test/Last.class")).exists();

    }

    @Test
    void errorInGeneratedSource_failsCompilation() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, Marker.class)
                .run(model -> generateCopy(self, model, "class NAME { Missing missing; }")));

        Compilation compilation = compile(processor, "@Marker class Sample {}");

        assertThat(compilation.success()).isFalse();
        assertThat(compilation.errors()).anySatisfy(error -> assertThat(error).contains("Missing"));

    }

    @Test
    void resource_isCopiedToOutput() throws IOException {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, Marker.class)
                .run(model -> write(
                        self.context().fileFactory().createWriter("META-INF/services/test.Service"), model.qualifiedName(), "\n")));

        Compilation compilation = compile(processor, "@Marker class Sample {}");

        assertThat(compilation.errors()).isEmpty();
        assertThat(Files.readString(output.resolve("META-INF/services/test.Service"))).isEqualTo("test.Sample\n");

    }

    @Test
    void writer_checksItsState() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, Marker.class)
                .run(_ -> {
                    FileWriter writer = self.context().fileFactory().createWriter("file.txt");

                    assertThatCode(writer::close).doesNotThrowAnyException();
                    assertThatThrownBy(() -> writer.write("")).isInstanceOf(MetaFileWriteException.class);

                    writer.open();
                    assertThat(writer.isOpened()).isTrue();
                    assertThatThrownBy(writer::open).isInstanceOf(MetaFileOpenException.class).hasMessageContaining("already");

                    assertThatCode(writer::close).doesNotThrowAnyException();
                    assertThat(writer.isOpened()).isFalse();
                    assertThatThrownBy(() -> writer.write("")).isInstanceOf(MetaFileWriteException.class);
                    assertThatCode(writer::close).doesNotThrowAnyException();

                    FileWriter duplicate = self.context().fileFactory().createWriter("file.txt");
                    assertThatThrownBy(duplicate::open).isInstanceOf(MetaFileOpenException.class).hasCauseInstanceOf(IOException.class);

                    self.seen.add("done");
                }));

        compile(processor, "@Marker class Sample {}");

        assertThat(processor.seen).containsExactly("done");

    }

}
