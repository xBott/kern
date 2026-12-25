package me.bottdev.kern.meta.core.models.variable;

import java.util.Optional;

public interface FieldModel extends VariableModel {

    /// Returns the qualified name of the declaring type.
    String owner();

    Optional<Object> constantValue();

}
