package me.bottdev.kern.meta.core;

import me.bottdev.kern.meta.core.models.ElementRepresentation;

public interface FileFactory {

    /// Creates a writer of a resource, for example `META-INF/services/com.example.Service`.
    /// Resources are only copied to the output, so use [#createSourceWriter] for Java code.
    ///
    /// @param path path relative to the output directory of the classes
    FileWriter createWriter(String path);

    /// Creates a writer of a Java source file, which is compiled together with the other sources
    /// and seen by processors in the next round.
    ///
    /// @param qualifiedName qualified name of the generated type, for example `com.example.Service`
    /// @param origins models the file is generated from, used by incremental builds
    FileWriter createSourceWriter(String qualifiedName, ElementRepresentation... origins);

}
