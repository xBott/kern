---
id: processor-models
title: Models of the source code
sidebar_label: Models of the source code
sidebar_position: 18
description: Read types, members and annotation values, and follow references between processed types.
---

# Models of the source code

You read the parts of annotated records and describe them as database tables. Module: `kern-meta-apt`.

Pipelines work with models, not with the elements of the compiler. Set up the project as in [Your first annotation processor](./annotation-processors.md).

## Read a type and its annotation

```java
// processor/src/main/java/com/example/processor/Table.java
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface Table {
    String name();
    boolean cached() default true;
}
```

```java
// processor/src/main/java/com/example/processor/TableProcessor.java
public class TableProcessor extends AbstractMetaProcessor {

    @Override
    protected void configure(ProcessorConfigurationBuilder builder) {
        builder.select(ModelKind.RECORD, Table.class).finish();
        builder.afterAll().generate(this::writeSchema);
    }

    private void writeSchema() {

        ModelIndex<RecordModel> tables = context().modelRegistry().indexOf(ModelKind.RECORD);
        StringBuilder schema = new StringBuilder();

        List<RecordModel> sorted = tables.all().stream()
                .sorted(Comparator.comparing(RecordModel::qualifiedName))
                .toList();

        for (RecordModel table : sorted) {
            Table annotation = table.annotation(Table.class).orElseThrow();
            schema.append(annotation.name()).append(" cached=").append(annotation.cached()).append("\n");

            for (RecordComponentModel column : table.components()) {
                String type = tables.resolve(column.type().as(ModelKind.RECORD))
                        .map(target -> "reference to " + target.simpleName())
                        .orElse(column.type().qualifiedName());
                schema.append("  ").append(column.simpleName()).append(": ").append(type).append("\n");
            }
        }

        try (FileWriter writer = context().fileFactory().createWriter("schema.txt")) {
            writer.open();
            writer.write(schema.toString());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to write schema", ex);
        }

    }

}
```

```java
// app/src/main/java/com/example/app/User.java
@Table(name = "users")
public record User(int id, String name) {}
```

```java
// app/src/main/java/com/example/app/Order.java
@Table(name = "orders", cached = false)
public record Order(int id, User buyer, List<String> items) {}
```

The file `schema.txt` in the compiled classes contains:

```text title="app/build/classes/java/main/schema.txt"
orders cached=false
  id: int
  buyer: reference to User
  items: java.util.List
users cached=true
  id: int
  name: java.lang.String
```

- `annotation(Table.class)` returns a real annotation object. It includes default values.
- `modelRegistry` keeps every element that a pipeline has processed. `resolve` finds one of them by its type.
- A `TypeRef` has a name and type arguments. For `items` they are `java.util.List` and one argument, `java.lang.String`.

## Choose the model kind

| `ModelKind` | Model | What it adds |
|---|---|---|
| `CLASS` | `ClassModel` | |
| `INTERFACE` | `InterfaceModel` | |
| `ENUM` | `EnumModel` | `constants` |
| `RECORD` | `RecordModel` | `components` |
| `ANNOTATION_TYPE` | `AnnotationTypeModel` | `elements` |
| `METHOD` | `MethodModel` | `returnType`, `isDefault` |
| `CONSTRUCTOR` | `ConstructorModel` | |
| `FIELD` | `FieldModel` | `owner`, `constantValue` |
| `PARAMETER` | `ParameterModel` | `owner` |
| `ENUM_CONSTANT` | `EnumConstantModel` | `owner` |
| `RECORD_COMPONENT` | `RecordComponentModel` | `owner` |
| `TYPE_PARAMETER` | `TypeParameterModel` | `owner`, `bounds` |
| `PACKAGE` | `PackageModel` | `qualifiedName`, `isUnnamed` |
| `ANNOTATION_ELEMENT` | `AnnotationElementModel` | `owner`, `type`, `defaultValue` |

All type models have a name, modifiers, annotations, the super type, interfaces, fields, methods, constructors and nested types.

## Read a class from an annotation

An annotation can contain a class, such as `@Handler(User.class)`. While the processor runs, `User` is not compiled yet, so it cannot be loaded. Read its name from the annotation model:

```java
// processor/src/main/java/com/example/processor/ClassNames.java
final class ClassNames {

    static String read(AnnotationModel annotation, String attribute) {
        return switch (annotation.values().get(attribute)) {
            case AnnotationValueModel.OfType type -> type.value().qualifiedName();
            case null, default -> throw new IllegalArgumentException(attribute + " is not a class");
        };
    }

}
```

`values()` contains only values that are written in the source code, without defaults.

:::warning
Calling the method of the annotation, such as `annotation.value()`, throws `UnsupportedOperationException` for a class from the same compilation. It works for classes that are already compiled, such as `String.class`.
:::

## Rules

- `ModelIndex.resolve` finds only elements that a pipeline has processed. A type without your annotation is not found.
- `superType` and `interfaces` are references. They do not contain the members of those types.
- Array types have the suffix `[]` in `qualifiedName`, for example `int[]`.
- `handle().raw()` returns the compiler element, if a model does not have what you need.

:::note
`EnumModel.fields()` contains the enum constants too. In the same way, `AnnotationTypeModel.methods()` contains the elements of the annotation.
:::

## Next

- [Generate files](./generating-files.md)
- [Reference: kern-meta](../reference.md#kern-meta)
