package me.bottdev.kern.meta.apt;

import me.bottdev.kern.meta.apt.models.AptElementHandle;
import me.bottdev.kern.meta.apt.models.AptModelFactory;
import me.bottdev.kern.meta.apt.models.ModelUtils;
import me.bottdev.kern.meta.core.*;
import me.bottdev.kern.meta.core.configuration.ProcessorConfiguration;
import me.bottdev.kern.meta.core.configuration.ProcessorConfigurationBuilder;
import me.bottdev.kern.meta.core.configuration.ProcessorConfigurationBuilderImpl;
import me.bottdev.kern.meta.core.configuration.bound.BoundPipeline;
import me.bottdev.kern.meta.core.configuration.bound.BoundPipelineContext;
import me.bottdev.kern.meta.core.configuration.standalone.StandalonePipelineContext;
import me.bottdev.kern.meta.core.exceptions.DeferException;
import me.bottdev.kern.meta.core.models.ElementRepresentation;
import me.bottdev.kern.meta.core.models.Model;
import me.bottdev.kern.meta.core.models.ModelFactory;
import me.bottdev.kern.meta.core.models.ModelKind;
import me.bottdev.kern.meta.core.models.ModelRegistry;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.QualifiedNameable;
import javax.lang.model.element.TypeElement;
import java.util.*;
import java.util.stream.Collectors;

public abstract class AbstractMetaProcessor extends AbstractProcessor {

    private Filer filer;
    private ProcessingContext context;
    private ModelFactory<Element> modelFactory;
    private ProcessorConfiguration configuration;

    private final AnnotatedElements annotatedElements = new AnnotatedElements();

    /// Keys of the elements that each pipeline has already handled.
    private final Map<BoundPipeline<?>, Set<String>> processed = new IdentityHashMap<>();

    /// Elements of the last round that refer to types that do not exist yet, with the reason.
    private final Map<String, String> deferred = new LinkedHashMap<>();

    public ProcessingContext context() {
        return context;
    }

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);

        this.filer = processingEnv.getFiler();

        Logger logger = new AptLogger(processingEnv.getMessager());
        FileFactory fileFactory = new AptFileFactory(filer);
        ModelRegistry modelRegistry = new ModelRegistry();

        context = new ProcessingContext(logger, fileFactory, modelRegistry);
        modelFactory = new AptModelFactory();

        ProcessorConfigurationBuilder configurationBuilder = new ProcessorConfigurationBuilderImpl(context);
        configure(configurationBuilder);
        configuration = configurationBuilder.build();

    }

    protected abstract void configure(ProcessorConfigurationBuilder builder);

    /// Runs the configured pipelines.
    ///
    /// @return always `false`, so other processors can see the same annotations
    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {

        if (roundEnv.processingOver()) {
            reportDeferred(roundEnv);
            if (context.logger().count(MessageType.ERROR) > 0) return false;
            runAfterAllPipelines();

        } else {
            runBoundPipelines(roundEnv);
            runAfterRoundPipelines();

        }

        return false;

    }

    private void runAfterAllPipelines() {
        StandalonePipelineContext pipelineContext = new StandalonePipelineContext(context);
        configuration.afterAllPipelines().forEach(pipeline -> pipeline.run(pipelineContext));
    }

    private void runAfterRoundPipelines() {
        StandalonePipelineContext pipelineContext = new StandalonePipelineContext(context);
        configuration.afterRoundPipelines().forEach(pipeline -> pipeline.run(pipelineContext));
    }

    private void runBoundPipelines(RoundEnvironment roundEnv) {

        deferred.clear();
        annotatedElements.addRound(roundEnv);

        for (BoundPipeline<?> pipeline : configuration.boundPipelines()) {
            for (Element element : findElements(pipeline, roundEnv)) {
                try {
                    runBoundPipeline(pipeline, element);

                } catch (DeferException ex) {
                    deferred.put(describe(element), ex.getMessage());

                }
            }

        }

    }

    private void runBoundPipeline(BoundPipeline<?> pipeline, Element element) {

        Set<String> processedKeys = processed.computeIfAbsent(pipeline, _ -> new HashSet<>());
        String key = element.getKind() + " " + ModelUtils.readKey(element);
        if (processedKeys.contains(key)) return;

        if (isSupported(element, List.of(pipeline))) {
            Model rawModel = modelFactory.create(element).orElseThrow();
            Model indexed = context.modelRegistry().register(pipeline.kind(), rawModel);
            pipeline.run(new BoundPipelineContext(indexed, context));

        } else {
            reportUnsupportedKind(pipeline, element);

        }

        processedKeys.add(key);

    }

    private static boolean isSupported(Element element, List<BoundPipeline<?>> pipelines) {
        Optional<ModelKind<?>> kind = AptModelFactory.kindOf(element);
        return pipelines.stream().anyMatch(pipeline -> kind.filter(pipeline.kind()::equals).isPresent());
    }

    private Set<Element> findElements(BoundPipeline<?> pipeline, RoundEnvironment roundEnv) {
        return annotatedElements.find(pipeline.annotationType(), roundEnv, processingEnv.getElementUtils());
    }

    /// Reports an element that no pipeline of the annotation can process.
    /// Only the first pipeline of the annotation reports, so there is one error per element.
    private void reportUnsupportedKind(BoundPipeline<?> pipeline, Element element) {

        List<BoundPipeline<?>> sameAnnotation = new ArrayList<>();
        for (BoundPipeline<?> other : configuration.boundPipelines()) {
            if (other.annotationType() == pipeline.annotationType()) sameAnnotation.add(other);
        }

        if (sameAnnotation.getFirst() != pipeline) return;

        List<Element> copies = AnnotatedElements.findCopies(
                element, pipeline.annotationType(), processingEnv.getElementUtils());
        if (!copies.getFirst().equals(element)) return;
        if (copies.stream().anyMatch(copy -> isSupported(copy, sameAnnotation))) return;

        String kind = AptModelFactory.kindOf(element)
                .map(ModelKind::toString)
                .orElseGet(() -> element.getKind().name().toLowerCase(Locale.ROOT));
        String expected = sameAnnotation.stream()
                .map(other -> other.kind().toString())
                .distinct()
                .collect(Collectors.joining(", "));

        ElementRepresentation representation = () -> new AptElementHandle(element);
        context.logger().message(
                MessageType.ERROR,
                "@" + pipeline.annotationType().getSimpleName() + " is not supported on " + kind + " "
                        + element + ". Expected: " + expected,
                representation
        );

    }

    /// Reports elements that still refer to unresolved types when there are no more rounds.
    private void reportDeferred(RoundEnvironment roundEnv) {

        if (deferred.isEmpty()) return;

        Map<String, Element> elements = new HashMap<>();
        for (BoundPipeline<?> pipeline : configuration.boundPipelines()) {
            findElements(pipeline, roundEnv).forEach(element -> elements.put(describe(element), element));
        }

        deferred.forEach((description, reason) -> {
            String message = "Failed to process " + description + ": " + reason;
            Element element = elements.get(description);

            if (element == null) {
                context.logger().message(MessageType.ERROR, message);
                return;
            }
            ElementRepresentation representation = () -> new AptElementHandle(element);
            context.logger().message(MessageType.ERROR, message, representation);
        });

    }

    private static String describe(Element element) {
        return element instanceof QualifiedNameable
                ? element.toString()
                : describe(element.getEnclosingElement()) + "#" + element;
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return configuration.supportedAnnotationTypes();
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    protected Filer filer() {
        return filer;
    }

}
