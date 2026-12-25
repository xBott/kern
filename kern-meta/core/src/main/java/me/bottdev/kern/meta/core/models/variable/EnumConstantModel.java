package me.bottdev.kern.meta.core.models.variable;

public interface EnumConstantModel extends VariableModel {

    /// Returns the qualified name of the declaring enum.
    String owner();

}
