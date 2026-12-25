package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.core.diagnostic.DiagnosticRuleResult;
import me.bottdev.kern.meta.core.models.ModelKind;
import me.bottdev.kern.meta.core.models.NamedModel;
import org.junit.jupiter.api.Test;

import javax.tools.Diagnostic;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PipelineTest extends CompilerTest {

    private static final String SOURCE = """
            @Marker class Good {}
            @Marker class Odd {}
            @Marker class Bad {}
            """;

    @Test
    void steps_runInOrder() {

        TestProcessor processor = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, Marker.class)
                .map(NamedModel::simpleName)
                .filter(name -> !name.equals("Odd"))
                .peek(name -> self.seen.add("peek " + name))
                .run(name -> self.seen.add("run " + name)));

        compile(processor, SOURCE);

        assertThat(processor.seen).containsExactly("peek Good", "run Good", "peek Bad", "run Bad");

    }

    @Test
    void validation_reportsOnElement_andStopsOnlyFailedOnes() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class)
                    .validate(rules -> rules
                            .rule(model -> model.simpleName().equals("Bad")
                                    ? DiagnosticRuleResult.error("bad class") : DiagnosticRuleResult.ok())
                            .rule(model -> model.simpleName().equals("Odd")
                                    ? DiagnosticRuleResult.warn("odd class") : DiagnosticRuleResult.ok()))
                    .run(model -> self.seen.add(model.simpleName()));
            builder.afterAll().run(() -> self.seen.add("afterAll"));
        });

        Compilation compilation = compile(processor, SOURCE);

        assertThat(compilation.success()).isFalse();
        assertThat(processor.seen).containsExactly("Good", "Odd");
        assertThat(compilation.diagnostics())
                .extracting(diagnostic -> diagnostic.getKind() + " " + diagnostic.getMessage(null) + " " + diagnostic.getLineNumber())
                .contains("WARNING odd class 4", "ERROR bad class 5");

    }

    @Test
    void hooks_runAfterEachRound_andOnceAtTheEnd() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class).run(model -> self.seen.add(model.simpleName()));
            builder.afterRound().run(() -> self.seen.add("afterRound"));
            builder.afterAll().map(() -> self.seen.size()).run(size -> self.seen.add("afterAll " + size));
        });
        processor.generateLate = true;

        Compilation compilation = compile(processor, "@Marker class Sample {}");

        assertThat(compilation.errors()).isEmpty();
        assertThat(processor.seen).containsExactly("Sample", "afterRound", "afterRound", "afterAll 3");

    }

    @Test
    void hookValidation_stopsHook() {

        TestProcessor processor = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class).finish();
            builder.afterAll()
                    .validate(rules -> rules.rule(() -> DiagnosticRuleResult.error("not ready")))
                    .run(() -> self.seen.add("run"));
            builder.afterAll()
                    .map(() -> "value")
                    .validate(rules -> rules
                            .rule(_ -> DiagnosticRuleResult.warn("strange"))
                            .rule(value -> DiagnosticRuleResult.error("wrong " + value)))
                    .run(self.seen::add);
        });

        Compilation compilation = compile(processor, "@Marker class Sample {}");

        assertThat(compilation.errors()).containsExactlyInAnyOrder("not ready", "wrong value");
        assertThat(compilation.messages(Diagnostic.Kind.WARNING)).contains("strange");
        assertThat(processor.seen).isEmpty();

    }

    @Test
    void annotations_stayVisibleToOtherProcessors() {

        TestProcessor first = new TestProcessor((self, builder) -> {
            builder.select(ModelKind.CLASS, Marker.class).generate(model -> self.seen.add(model.simpleName()));
            builder.afterRound().generate(() -> self.seen.add("afterRound"));
        });
        TestProcessor second = new TestProcessor((self, builder) -> builder.select(ModelKind.CLASS, Marker.class)
                .run(model -> self.seen.add(model.simpleName())));

        compile(List.of(first, second), Map.of(
                "Sample", "package test; @me.bottdev.kern.meta.apt.CompilerTest.Marker class Sample {}"));

        assertThat(first.seen).startsWith("Sample", "afterRound");
        assertThat(second.seen).containsExactly("Sample");

    }

}
