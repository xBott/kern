package me.bottdev.kern.meta.core.models;

import java.util.List;

public interface TypeParameterModel extends NamedModel {

    /// Returns the qualified name of the declaring type, or the signature of the declaring method or constructor.
    String owner();

    List<TypeRef> bounds();

}
