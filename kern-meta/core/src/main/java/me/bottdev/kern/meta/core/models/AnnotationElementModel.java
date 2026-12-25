package me.bottdev.kern.meta.core.models;

import java.util.Optional;

public interface AnnotationElementModel extends NamedModel {

    /// Returns the qualified name of the declaring annotation type.
    String owner();

    TypeRef type();
    Optional<AnnotationValueModel> defaultValue();

}
