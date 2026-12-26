---
id: processor-pipelines
title: Processor pipelines
sidebar_label: Processor pipelines
sidebar_position: 17
description: Select, check, transform and collect annotated elements, and run code after each round or at the end.
---

# Processor pipelines

You build a processor that checks methods with `@Route`, reports errors and warnings, and writes a list of routes. Module: `kern-meta-apt`.

Set up the project as in [Your first annotation processor](./annotation-processors.md).

## Write a pipeline

```java
// processor/src/main/java/com/example/processor/Route.java
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.METHOD)
public @interface Route {
    String value();
}
```

```java
// processor/src/main/java/com/example/processor/RouteProcessor.java
public class RouteProcessor extends AbstractMetaProcessor {

    private final List<String> routes = new ArrayList<>();

    @Override
    protected void configure(ProcessorConfigurationBuilder builder) {

        builder.select(ModelKind.METHOD, Route.class)
                .validate(rules -> rules
                        .rule(method -> method.modifiers().contains(new Modifier("PUBLIC"))
                                ? DiagnosticRuleResult.ok()
                                : DiagnosticRuleResult.error("A route must be public"))
                        .rule(method -> pathOf(method).startsWith("/")
                                ? DiagnosticRuleResult.ok()
                                : DiagnosticRuleResult.warn("A route should start with /")))
                .filter(method -> !pathOf(method).startsWith("/internal"))
                .map(method -> pathOf(method) + " " + method.signature())
                .run(routes::add);

        builder.afterAll()
                .validate(rules -> rules.rule(() -> routes.isEmpty()
                        ? DiagnosticRuleResult.warn("No routes found")
                        : DiagnosticRuleResult.ok()))
                .map(() -> routes.stream().sorted().collect(Collectors.joining("\n")))
                .generate(this::write);

    }

    private static String pathOf(MethodModel method) {
        return method.annotation(Route.class).orElseThrow().value();
    }

    private void write(String text) {
        try (FileWriter writer = context().fileFactory().createWriter("routes.txt")) {
            writer.open();
            writer.write(text);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to write routes", ex);
        }
    }

}
```

Use it in the `app` module:

```java
// app/src/main/java/com/example/app/UserApi.java
public class UserApi {

    @Route("/users")
    public void list() {}

    @Route("/users/find")
    public void find(String name) {}

    @Route("/internal/health")
    public void health() {}

}
```

The file `routes.txt` in the compiled classes contains:

```text title="app/build/classes/java/main/routes.txt"
/users com.example.app.UserApi#list()
/users/find com.example.app.UserApi#find(java.lang.String)
```

A class that breaks both rules gives one warning and one error, each at its method:

```java
// app/src/main/java/com/example/app/BrokenApi.java
public class BrokenApi {

    @Route("broken")
    void run() {}

}
```

```text title="Compiler output"
warning: A route should start with /
error: A route must be public
```

## Choose the steps

| Step | What it does |
|---|---|
| `validate` | Checks rules. An error skips the element and fails the compilation. A warning does not |
| `filter` | Skips elements without a message |
| `map` | Changes the value for the next steps |
| `peek` | Runs an action and keeps the value |
| `run` | Ends the pipeline with an action |
| `generate` | The same as `run`. Use it for actions that write files |
| `finish` | Ends the pipeline without an action, for pipelines that only validate |

:::warning
A pipeline exists only after `run`, `generate` or `finish`. Without one of them it does nothing, and there is no error.
:::

:::tip
Call `validate` before `map`. After `map` the value is usually not a model, so the message has no position in the source code.
:::

## Run code after the pipelines

| Method | When it runs |
|---|---|
| `afterRound()` | After every processing round. There are more rounds when files are generated |
| `afterAll()` | Once at the end, if this processor reported no errors |

Both start a pipeline without an element. It has the steps `validate`, `map`, `run`, `generate` and `finish`. After `map` you can also use `filter` and `peek`.

## Rules

- You can use `select` several times, also for the same annotation. Each pipeline sees each element once.
- To accept an annotation on several kinds, such as classes and records, write one `select` for each kind. An annotation on any other kind is an error: `@Route is not supported on ...`.
- Write modifiers in upper case: `new Modifier("PUBLIC")`. `new Modifier("public")` never matches.
- Use `context().logger()` for your own messages. Pass a model as the last argument to show the message at its position.
- An exception in a pipeline stops the compiler. For problems in the code of the user, use `validate`.

:::warning
A repeated annotation is not found. If a method has `@Route` twice, the compiler wraps both into the container annotation, and `select(ModelKind.METHOD, Route.class)` skips the method without a message. Also select the container annotation, such as `Routes.class`.
:::

:::warning
The compiler starts a processor only if one of its annotations is used. If there are none, `afterAll` does not run either, so the message `No routes found` appears only when all routes are filtered out.
:::

:::warning
`afterAll` checks only errors that this processor reported. It still runs if the code has other compile errors.
:::

## Next

- [Models of the source code](./processor-models.md)
- [Generate files](./generating-files.md)
