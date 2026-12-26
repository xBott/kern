---
id: annotation-processors
title: Your first annotation processor
sidebar_label: First annotation processor
sidebar_position: 16
description: Set up a project with an annotation processor that checks classes and writes a file.
---

# Your first annotation processor

You write a processor that checks all classes with `@Service` and writes their names to a file. Module: `kern-meta-apt`.

An annotation processor runs inside the compiler. It must be compiled before the code that uses it, so you need two Gradle modules: `processor` and `app`.

## Set up the modules

```kotlin
// settings.gradle.kts
rootProject.name = "services"
include("processor", "app")
```

```kotlin
// processor/build.gradle.kts
plugins {
    java
}

repositories {
    mavenCentral()
    maven("https://reposlite.nimbra.net/releases")
}

dependencies {
    implementation("me.bottdev:kern-meta-apt:0.1.0")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}
```

```kotlin
// app/build.gradle.kts
plugins {
    java
}

repositories {
    mavenCentral()
    maven("https://reposlite.nimbra.net/releases")
}

dependencies {
    compileOnly(project(":processor"))
    annotationProcessor(project(":processor"))
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}
```

`compileOnly` lets the code use the annotation. `annotationProcessor` runs the processor.

## Write the annotation

```java
// processor/src/main/java/com/example/processor/Service.java
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface Service {}
```

## Write the processor

Extend `AbstractMetaProcessor` and describe the work in `configure`:

```java
// processor/src/main/java/com/example/processor/ServiceProcessor.java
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
            writer.write(services.stream().sorted().collect(Collectors.joining("\n")));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to write services", ex);
        }
    }

}
```

1. `select` takes every class with `@Service`.
2. `validate` reports an error at the class and skips it.
3. `map` and `run` save the name of the class.
4. `afterAll` runs once at the end, if there are no errors.

:::warning
Import `Modifier` and `FileWriter` from `me.bottdev.kern.meta.core`, not from `javax.lang.model` or `java.io`.
:::

## Register the processor

The compiler finds processors through a service file. Create `processor/src/main/resources/META-INF/services/javax.annotation.processing.Processor` with the full name of the class:

```text title="processor/src/main/resources/META-INF/services/javax.annotation.processing.Processor"
com.example.processor.ServiceProcessor
```

:::warning
Without this file the processor does not run, and there is no error or warning.
:::

## Use it

```java
// app/src/main/java/com/example/app/MailService.java
@Service
public class MailService {}
```

```java
// app/src/main/java/com/example/app/UserService.java
@Service
public class UserService {}
```

```bash
gradle :app:compileJava
```

The file `app/build/classes/java/main/META-INF/services.txt` now contains:

```text title="app/build/classes/java/main/META-INF/services.txt"
com.example.app.MailService
com.example.app.UserService
```

Now add a class that breaks the rule. The error is shown at the class:

```java
// app/src/main/java/com/example/app/PushService.java
@Service
public abstract class PushService {}
```

```text title="Compiler output"
error: A service can not be abstract
public abstract class PushService {}
```

## Use Maven

Put the processor on the processor path of the compiler plugin. Since Java 23 the compiler does not look for processors on the normal class path.

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>3.14.1</version>
    <configuration>
        <annotationProcessorPaths>
            <path>
                <groupId>com.example</groupId>
                <artifactId>processor</artifactId>
                <version>1.0.0</version>
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

## Rules

- Do not override `process` or `getSupportedAnnotationTypes`. Kern gets the annotations from your `select` calls.
- The order of the elements depends on the build tool. Sort them before you write, so that the file is the same in every build.
- The processor object lives for one compilation, so you can collect data in its fields.
- Do not use `context()` in the constructor or in field initializers. It is `null` until the compiler starts the processor.

## Next

- [Processor pipelines](./processor-pipelines.md)
- [Models of the source code](./processor-models.md)
