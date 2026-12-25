package me.bottdev.kern.meta.apt.models;

import me.bottdev.kern.meta.core.models.*;

import javax.lang.model.element.PackageElement;
import java.util.List;

public record AptPackageModel(
        ElementHandle handle,
        String qualifiedName,
        List<AnnotationModel> annotations,
        boolean isUnnamed
) implements PackageModel {

    public static AptPackageModel of(PackageElement element) {
        return new AptPackageModel(
                new AptElementHandle(element),
                element.getQualifiedName().toString(),
                ModelUtils.readAnnotations(element),
                element.isUnnamed()
        );
    }

    @Override public ModelKind<PackageModel> kind() { return ModelKind.PACKAGE; }

}
