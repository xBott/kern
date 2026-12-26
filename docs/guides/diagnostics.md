---
id: diagnostics
title: Diagnostics
sidebar_label: Diagnostics
sidebar_position: 3
description: Collect several errors and warnings and return them together with DiagnosticResult.
---

# Diagnostics

You check a configuration, collect all its problems, and return them together. Module: `kern-commons`.

A `Result` holds one error. Use diagnostics when one operation can find several problems, or when it can succeed with warnings.

## Describe a problem

Implement `Diagnostic`. A record is enough:

```java
record ConfigProblem(DiagnosticSeverity severity, String type, String message) implements Diagnostic {

    static ConfigProblem error(String message) {
        return new ConfigProblem(DiagnosticSeverity.ERROR, "invalid_config", message);
    }

    static ConfigProblem warn(String message) {
        return new ConfigProblem(DiagnosticSeverity.WARN, "strange_config", message);
    }

}
```

`type` is a stable name for logs and tests. `message` is the text for people.

## Collect and return problems

```java
record Config(String host, int port) {}

class Configs {

    static DiagnosticResult<Config, ConfigProblem> check(Config config) {

        DiagnosticsBuilder<ConfigProblem> problems = ListDiagnostics.builder();
        if (config.host().isBlank()) problems.append(ConfigProblem.error("Host is empty"));
        if (config.port() < 0) problems.append(ConfigProblem.error("Port is negative"));
        if (config.port() == 80) problems.append(ConfigProblem.warn("Port 80 needs root"));

        return problems.has(DiagnosticSeverity.ERROR)
                ? DiagnosticResult.failure(problems.build())
                : DiagnosticResult.success(config, problems.build());

    }

}

DiagnosticResult<Config, ConfigProblem> good = Configs.check(new Config("localhost", 80));
System.out.println(good.isPresent());
good.ifDiagnosticsPresent(found -> found.forEach(problem -> System.out.println(problem.message())));
```

```text title="Output"
true
Port 80 needs root
```

## Handle a failure

`fold` works as in `Result`. `unwrapOrThrow` puts all errors into one exception:

```java
DiagnosticResult<Config, ConfigProblem> bad = Configs.check(new Config("", -1));

String summary = bad.fold(
        config -> "Valid",
        problems -> problems.size() + " problems"
);
System.out.println(summary);

try {
    bad.unwrapOrThrow();
} catch (DiagnosticException ex) {
    System.out.print(ex.getMessage());
}
```

```text title="Output"
2 problems
Diagnostics contain 2 error(s):
  1) Host is empty
  2) Port is negative
```

## Report problems while you work

Use a `DiagnosticSink` when problems must be visible at once, for example in a log. `BufferedDiagnosticSink` also keeps the latest ones:

```java
BufferedDiagnosticSink<ConfigProblem> sink = new BufferedDiagnosticSink<>(
        2, problem -> System.out.println("LOG " + problem.message()));

sink.accept(ConfigProblem.error("first"));
sink.accept(ConfigProblem.warn("second"));
sink.accept(ConfigProblem.warn("third"));

System.out.println(sink.getDiagnostics().all().stream().map(ConfigProblem::message).toList());
System.out.println(sink.hasErrors());
```

```text title="Output"
LOG first
LOG second
LOG third
[second, third]
true
```

The buffer holds two problems, so the first one is overwritten. `hasErrors` still counts it, until you call `clear`.

## Rules

- `DiagnosticResult.success` throws `IllegalArgumentException` if the diagnostics contain an error.
- `unwrapDiagnostics` returns `null` for `DiagnosticResult.success(value)`. Use `ifDiagnosticsPresent` or `hasDiagnostics` instead.
- Override `details` to add fields for structured logs. `metadata` returns them together with the type and the severity.
- `DiagnosticSink.andThen` joins two sinks. `DiagnosticSink.forwarding` makes a sink from a logger, and `DiagnosticSink.noOp` ignores everything.

:::warning
The capacity of `BufferedDiagnosticSink` must be a power of two, such as 64 or 128. Other values throw `IllegalArgumentException`.
:::

:::warning
`DiagnosticException` lists only errors. If a failure contains only warnings, its message is `Diagnostics are empty.` The warnings are still available from `getDiagnostics`.
:::

## Next

- [Lazy values and buffers](./lazy-and-buffers.md)
- [Dependencies](./dependencies.md), which returns its problems as diagnostics
- [Reference: kern-commons](../reference.md#kern-commons)
