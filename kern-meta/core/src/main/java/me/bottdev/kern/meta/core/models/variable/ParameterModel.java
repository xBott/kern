package me.bottdev.kern.meta.core.models.variable;

public interface ParameterModel extends VariableModel {

    /// Returns the signature of the declaring method or constructor.
    String owner();

}
