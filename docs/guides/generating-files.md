---
id: generating-files
title: Generate files
sidebar_label: Generate files
sidebar_position: 19
description: Generate Java classes and resource files, and handle types that do not exist yet.
---

# Generate files

You generate a Java class for every annotated record and use it in the same project. Module: `kern-meta-apt`.

Set up the project as in [Your first annotation processor](./annotation-processors.md).

## Generate a class

```java
// processor/src/main/java/com/example/processor/Describe.java
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface Describe {}
```

```java
// processor/src/main/java/com/example/processor/DescribeProcessor.java
public class DescribeProcessor extends AbstractMetaProcessor {

    @Override
    protected void configure(ProcessorConfigurationBuilder builder) {
        builder.select(ModelKind.RECORD, Describe.class).generate(this::writeDescriber);
    }

    private void writeDescriber(RecordModel type) {

        String name = type.simpleName() + "Describer";
        String parts = type.components().stream()
                .map(component -> "\"%1$s=\" + value.%1$s()".formatted(component.simpleName()))
                .collect(Collectors.joining(" + \", \" + "));

        String source = """
                package %s;

                public final class %s {
                    public static String describe(%s value) {
                        return %s;
                    }
                }
                """.formatted(type.packageName(), name, type.simpleName(), parts);

        try (FileWriter writer = context().fileFactory().createSourceWriter(type.packageName() + "." + name, type)) {
            writer.open();
            writer.write(source);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to write " + name, ex);
        }

    }

}
```

The code of the `app` module can use the generated class at once:

```java
// app/src/main/java/com/example/app/Point.java
@Describe
public record Point(int x, int y) {}
```

```java
// app/src/main/java/com/example/app/Main.java
public class Main {

    public static void main(String[] args) {
        System.out.println(PointDescriber.describe(new Point(3, 4)));
    }

}
```

```text title="Output"
x=3, y=4
```

## Choose the writer

| Method | Use it for | The name is |
|---|---|---|
| `createSourceWriter` | Java classes. They are compiled together with the project | The full class name, such as `com.example.app.PointDescriber` |
| `createWriter` | Other files, such as lists and configuration. They are only copied to the output | A path, such as `META-INF/services.txt` |

Pass the models that the class is made from as the last arguments of `createSourceWriter`. Build tools use them for incremental builds.

Call `open` before `write`, and use `try` so that the file is closed. The writer throws `MetaFileOpenException` and `MetaFileWriteException`, which are unchecked. `close` can throw any `Exception`.

## Choose when to write

| Where | Use it for |
|---|---|
| `select(...).generate(...)` | One file for each element |
| `afterAll().generate(...)` | One resource file for all elements |
| `afterRound().generate(...)` | One Java class for all elements |

`afterRound` runs in every round, but a file can be created only once. Remember that you wrote it:

```java
// processor/src/main/java/com/example/processor/IndexProcessor.java
public class IndexProcessor extends AbstractMetaProcessor {

    private final List<String> names = new ArrayList<>();
    private boolean isWritten = false;

    @Override
    protected void configure(ProcessorConfigurationBuilder builder) {
        builder.select(ModelKind.RECORD, Describe.class).map(RecordModel::simpleName).run(names::add);
        builder.afterRound().generate(this::writeIndex);
    }

    private void writeIndex() {
        if (isWritten || names.isEmpty()) return;
        isWritten = true;
        try (FileWriter writer = context().fileFactory().createSourceWriter("com.example.app.RecordIndex")) {
            writer.open();
            writer.write("""
                    package com.example.app;

                    public final class RecordIndex {
                        public static final String NAMES = "%s";
                    }
                    """.formatted(names.stream().sorted().collect(Collectors.joining(","))));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to write the index", ex);
        }
    }

}
```

This index contains the elements of the first round only. Annotated records that another processor generates later are not in it.

:::warning
Do not generate Java classes in `afterAll`. They are compiled, but other processors do not see them, and the compiler prints `File for type '...' created in the last round will not be subject to annotation processing.` With `-Werror` this fails the build.
:::

## Use types that are not generated yet

Annotated code can use a class that another processor generates later. Kern waits: it skips the element in this round and tries again in the next one. You do not need to do anything.

If the type never appears, you get an error at the element:

```java
// app/src/main/java/com/example/app/Broken.java
@Describe
public record Broken(Missing value) {}
```

```text title="Compiler output"
error: Failed to process com.example.app.Broken: Type Missing is not resolved yet. Probably, it was not generated in this round.
```

You can also throw `DeferException` in `run`, `generate`, `map`, `filter` or `peek` to try an element again in the next round. The whole pipeline runs again for this element, so throw before you change anything.

:::warning
Do not throw `DeferException` inside a `validate` rule. It is wrapped into `DiagnosticCheckException` and stops the compiler.
:::

## Next

- [Reference: kern-meta](../reference.md#kern-meta)
- [Troubleshooting](../troubleshooting.md#annotation-processors)
