---
id: getting-started
title: Getting started
sidebar_label: Getting started
sidebar_position: 2
description: Add Kern to a Gradle or Maven project and run a first example.
---

# Getting started

You add one Kern module to your project and find the shortest path in a small graph.

## Requirements

- **Java 25** or newer, to compile and to run.
- Gradle or Maven. The examples use the Gradle Kotlin DSL.

## Add the dependency

Kern is not on Maven Central, so add its repository. Keep Maven Central too, because some modules use libraries from there.

### Gradle

```kotlin
// build.gradle.kts
plugins {
    application
}

repositories {
    mavenCentral()
    maven("https://reposlite.nimbra.net/releases")
}

dependencies {
    implementation("me.bottdev:kern-struct:0.1.0")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

application {
    mainClass = "Main"
}
```

### Maven

```xml
<properties>
    <maven.compiler.release>25</maven.compiler.release>
</properties>

<repositories>
    <repository>
        <id>kern</id>
        <url>https://reposlite.nimbra.net/releases</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>me.bottdev</groupId>
        <artifactId>kern-struct</artifactId>
        <version>0.1.0</version>
    </dependency>
</dependencies>
```

### Choose a module

Replace `kern-struct` with the module you need. Every module has the group `me.bottdev`.

| Artifact | Also brings |
|---|---|
| `kern-commons` | JSpecify annotations |
| `kern-struct` | `kern-commons` |
| `kern-dependency-simple` | `kern-dependency-api`, `kern-struct`, `kern-commons` |
| `kern-dependency-versioned` | `kern-dependency-api`, `kern-struct`, `kern-commons`, semver4j |
| `kern-meta-apt` | `kern-meta-core`, `kern-commons` |

:::note
There are no artifacts called `kern-dependency` or `kern-meta`. Use their submodules.
:::

You can see the published versions in the [repository](https://reposlite.nimbra.net/#/releases/me/bottdev).

## Write the first program

Put this into `src/main/java/Main.java`:

```java
public class Main {

    public static void main(String[] args) {

        Graph<String, WeightedDirected<String>> roads = new AdjacencyListGraphBuilder<String, WeightedDirected<String>>()
                .addEdge(EndpointPairs.weightedDirected("A", "B", 1))
                .addEdge(EndpointPairs.weightedDirected("B", "C", 2))
                .addEdge(EndpointPairs.weightedDirected("A", "C", 10))
                .immutable();

        WeightedPath<String> path = new DijkstraPathFinder()
                .find(new GraphPathAdapter<>(roads), "A", "C")
                .orElseThrow();

        System.out.println(path.nodes());
        System.out.println(path.distance());

    }

}
```

Your IDE can add the imports. The types are in these packages:

| Type | Package |
|---|---|
| `Graph`, `GraphPathAdapter`, `EndpointPairs` | `me.bottdev.kern.struct.graph` |
| `WeightedDirected` | `me.bottdev.kern.struct.graph.endpoints` |
| `AdjacencyListGraphBuilder` | `me.bottdev.kern.struct.graph.adjacency` |
| `DijkstraPathFinder` | `me.bottdev.kern.struct.algorithms.shortestpath` |
| `WeightedPath` | `me.bottdev.kern.struct.paths` |

Run it:

```bash
gradle run
```

```text title="Output"
[A, B, C]
3.0
```

The direct road from `A` to `C` costs 10, so the path through `B` is shorter.

## If it does not work

- `Could not find me.bottdev:kern-struct`: the repository is missing. See [Troubleshooting](./troubleshooting.md#could-not-find-mebottdev).
- `is only compatible with JVM runtime version 25 or newer`: the project uses an older Java. See [Troubleshooting](./troubleshooting.md#only-compatible-with-jvm-runtime-version-25).

## Next

- [Typed keys and registries](./guides/typed-keys.md), the first guide
- [Graphs](./guides/graphs.md), if you want to continue with this example
- [Your first annotation processor](./guides/annotation-processors.md), which needs a different setup
