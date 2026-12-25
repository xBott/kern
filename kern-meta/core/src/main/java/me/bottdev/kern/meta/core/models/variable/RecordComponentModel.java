package me.bottdev.kern.meta.core.models.variable;

public interface RecordComponentModel extends VariableModel {

    /// Returns the qualified name of the declaring record.
    String owner();

}
