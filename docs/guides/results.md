---
id: results
title: Results
sidebar_label: Results
sidebar_position: 2
description: Return expected failures as values with Result.
---

# Results

You write a method that returns either a value or an error, and you handle both cases. Module: `kern-commons`.

Use `Result` for failures that are expected, such as wrong user input. The caller sees in the method signature that the call can fail.

## Return a result

```java
class Ports {

    static Result<Integer, String> parse(String text) {
        if (!text.matches("\\d{1,5}")) return Result.error("'" + text + "' is not a number");
        return Result.ok(Integer.parseInt(text));
    }

    static Result<Integer, String> check(int port) {
        return port <= 65535 ? Result.ok(port) : Result.error(port + " is too large");
    }

}

System.out.println(Ports.parse("8080"));
System.out.println(Ports.parse("http"));
```

```text title="Output"
Ok[value=8080]
Error[error='http' is not a number]
```

## Handle both cases

`fold` turns the result into one value. You must handle the error, so you cannot forget it.

```java
String text = Ports.parse("http").fold(
        port -> "Port " + port,
        error -> "Failed: " + error
);
System.out.println(text);
```

```text title="Output"
Failed: 'http' is not a number
```

`Result` is a sealed interface, so a `switch` works too:

```java
switch (Ports.parse("8080")) {
    case Result.Ok(var port) -> System.out.println("Port " + port);
    case Result.Error(var error) -> System.out.println("Failed: " + error);
}
```

```text title="Output"
Port 8080
```

## Chain steps

`flatMap` starts another step that can fail. It skips the step when the result is already an error.

```java
Result<Integer, String> checked = Ports.parse("70000").flatMap(Ports::check);

System.out.println(checked);
System.out.println(checked.unwrapOr(8080));
```

```text title="Output"
Error[error=70000 is too large]
8080
```

`map` changes the value and skips an error in the same way. Use it as the last step, before `unwrapOr`, `toOptional` or `ifPresent`:

```java
System.out.println(Ports.parse("8080").map(port -> "localhost:" + port).unwrapOr("no address"));
```

```text title="Output"
localhost:8080
```

:::warning
`map` returns an `ObjectWrapper`, not a `Result`, so you cannot call `fold` or `unwrapError` after it. To continue with a `Result`, use `flatMap` and wrap the value: `result.flatMap(port -> Result.ok("localhost:" + port))`. `DiagnosticResult.map` has the same limit.
:::

## Rules

- `unwrap` throws `IllegalStateException` for an error, and `unwrapError` does the same for a value. Call `isOk` or `isError` first, or use `fold`.
- `mapError` changes the error and keeps the value.
- `ifOk` and `ifError` run an action for one of the cases.
- `toOptional` drops the error.

:::warning
In `flatMap`, always return the same kind of wrapper. The compiler also accepts a function that returns a `DiagnosticResult`, but the call then throws `ClassCastException` when the result is an error.
:::

:::warning
Do not put `null` into a result. `Result.ok(null)` and a `map` function that returns `null` are not rejected. You get a successful result without a value, and `toOptional` throws `NullPointerException`.
:::

## Next

- [Diagnostics](./diagnostics.md), when one operation can report several problems
- [Reference: kern-commons](../reference.md#kern-commons)
