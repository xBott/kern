# Kern

Kern is a set of small Java libraries: common utilities, graphs and grids, dependency resolution and annotation processing. Each module can be used on its own.

> Kern is still in development. The API can change between versions until `1.0.0`.

## Modules

| Module | What it does |
|---|---|
| `kern-commons` | Results with diagnostics, typed keys, registries, a ring buffer, lazy values |
| `kern-struct` | Graphs, grids and matrices, with traversal, shortest path, sorting and cycle detection |
| `kern-dependency-simple` | Puts objects in the order in which their dependencies need them |
| `kern-dependency-versioned` | The same, and also checks version ranges |
| `kern-meta-apt` | Framework for annotation processors |

`kern-dependency-api` and `kern-meta-core` contain the shared interfaces and are added automatically.

## Installation

Kern needs **Java 25** or newer.

```kotlin
repositories {
    mavenCentral()
    maven("https://reposlite.nimbra.net/snapshots")
}

dependencies {
    implementation("me.bottdev:kern-struct:<version>")
}
```

You can find the published versions [here](https://reposlite.nimbra.net/#/snapshots/me/bottdev).

## Examples

Imports are left out.

### kern-commons

A typed key joins a class with an optional name, so a registry returns the right type without casts:

```java
TypedKey<Integer> port = KeyUtils.key(Integer.class, "port");
TypedKey<String> host = KeyUtils.key(String.class, "host");

TypedKeyRegistry<Object> settings = new SimpleTypedKeyRegistry<>()
        .register(port, 8080)
        .register(host, "localhost");

int value = settings.get(port); // 8080
```

`Result` is for failures that are expected, so they are values and not exceptions:

```java
Result<Integer, String> result = Result.error("Port is not a number");

String text = result.fold(
        number -> "Port " + number,
        error -> "Failed: " + error
); // Failed: Port is not a number
```

### kern-struct

Find the shortest path in a weighted graph:

```java
Graph<String, WeightedDirected<String>> roads = new AdjacencyListGraphBuilder<String, WeightedDirected<String>>()
        .addNode("A").addNode("B").addNode("C")
        .addEdge(EndpointPairs.weightedDirected("A", "B", 1))
        .addEdge(EndpointPairs.weightedDirected("B", "C", 2))
        .addEdge(EndpointPairs.weightedDirected("A", "C", 10))
        .immutable();

WeightedPath<String> path = new DijkstraPathFinder()
        .find(new GraphPathAdapter<>(roads), "A", "C")
        .orElseThrow();

path.nodes();    // [A, B, C]
path.distance(); // 3.0
```

Rotate a grid clockwise by a multiple of 90°. The source grid does not change:

```java
Grid<Character> room = new ArrayGridBuilder<Character>(3, 2)
        .row(0, new Character[]{'A', 'B', 'C'})
        .row(1, new Character[]{'D', 'E', 'F'})
        .immutable();

Grid<Character> rotated = room.rotate(90).immutable();
// D A
// E B
// F C
```

### kern-dependency

Describe what each object needs, and the resolver returns them in the right order. Objects in the same layer do not depend on each other, so they can be processed at the same time:

```java
record Module(
        String dependencyKey,
        String version,
        List<VersionedDependencyRequest<String>> getVersionedDependencies
) implements VersionedDependencyAware<String> {}

var core = new Module("core", "1.4.0", List.of());
var web = new Module("web", "2.0.0", List.of(
        new VersionedDependencyRequest<>("core", DependencyLink.REQUIRED, DependOrder.AFTER, ">=1.2.0 <2.0.0")
));

var modules = SimpleDependentContainer.<String, Module>builder().add(web).add(core).build();
var resolver = new GraphVersionedDependencyResolver(new KahnSorter(new SimpleCycleDetector()));

String order = resolver.resolve(modules).fold(
        resolution -> "Load " + resolution.ordered().stream().map(Module::dependencyKey).toList(),
        problems -> "Failed: " + problems.all().stream().map(Diagnostic::message).toList()
); // Load [core, web]
```

All problems are reported together: missing dependencies, wrong versions and cycles. Use `kern-dependency-simple` if you do not need versions.

### kern-meta

Describe an annotation processor as a pipeline. This one checks that classes with `@Service` are not abstract, and writes their names to a file:

```java
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface Service {}
```

```java
public class ServiceProcessor extends AbstractMetaProcessor {

    private final List<String> services = new ArrayList<>();

    @Override
    protected void configure(ProcessorConfigurationBuilder builder) {

        builder.select(ModelKind.CLASS, Service.class)
                .validate(rules -> rules.rule(type -> type.modifiers().contains(new Modifier("ABSTRACT"))
                        ? DiagnosticRuleResult.error("A service can not be abstract")
                        : DiagnosticRuleResult.ok()))
                .map(TypeModel::qualifiedName)
                .run(services::add);

        builder.afterAll().generate(this::writeServices);

    }

    private void writeServices() {
        try (FileWriter writer = context().fileFactory().createWriter("META-INF/services.txt")) {
            writer.open();
            writer.write(String.join("\n", services));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to write services", ex);
        }
    }

}
```

Like any annotation processor, it must be listed in `META-INF/services/javax.annotation.processing.Processor`. The error is shown at the class that caused it.

## Building

```bash
./gradlew build
```

After you change a dependency, update the lock files:

```bash
./gradlew resolveAndLockAll --write-locks --no-configuration-cache
```

## License

Copyright 2026 xBott. Licensed under the [Apache License 2.0](LICENSE).
