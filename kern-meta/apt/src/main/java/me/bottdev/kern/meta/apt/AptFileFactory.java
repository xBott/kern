package me.bottdev.kern.meta.apt;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.bottdev.kern.meta.core.FileFactory;
import me.bottdev.kern.meta.core.FileWriter;
import me.bottdev.kern.meta.core.models.ElementRepresentation;

import javax.annotation.processing.Filer;
import javax.lang.model.element.Element;
import javax.tools.StandardLocation;
import java.util.Arrays;

@RequiredArgsConstructor
public class AptFileFactory implements FileFactory {

    @Getter
    private final Filer filer;

    @Override
    public FileWriter createWriter(String path) {
        return new AptFileWriter(path, () -> filer.createResource(StandardLocation.CLASS_OUTPUT, "", path));
    }

    @Override
    public FileWriter createSourceWriter(String qualifiedName, ElementRepresentation... origins) {
        Element[] elements = Arrays.stream(origins)
                .map(origin -> origin.handle().raw())
                .filter(Element.class::isInstance)
                .toArray(Element[]::new);
        return new AptFileWriter(qualifiedName, () -> filer.createSourceFile(qualifiedName, elements));
    }

}
