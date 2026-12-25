package me.bottdev.kern.meta.apt.models;

import me.bottdev.kern.meta.apt.models.executable.AptExecutableModelReader;
import me.bottdev.kern.meta.apt.models.type.*;
import me.bottdev.kern.meta.apt.models.variable.AptVariableModelReader;
import me.bottdev.kern.meta.core.models.Model;
import me.bottdev.kern.meta.core.models.ModelFactory;
import me.bottdev.kern.meta.core.models.ModelKind;

import javax.lang.model.element.*;
import java.util.Optional;

public class AptModelFactory implements ModelFactory<Element> {

    /// Returns the kind of the model created for the element, or nothing if there is no such model.
    public static Optional<ModelKind<?>> kindOf(Element element) {
        return Optional.ofNullable(switch (element.getKind()) {
            case CLASS -> ModelKind.CLASS;
            case INTERFACE -> ModelKind.INTERFACE;
            case ENUM -> ModelKind.ENUM;
            case RECORD -> ModelKind.RECORD;
            case ANNOTATION_TYPE -> ModelKind.ANNOTATION_TYPE;
            case METHOD -> element.getEnclosingElement().getKind() == ElementKind.ANNOTATION_TYPE
                    ? ModelKind.ANNOTATION_ELEMENT
                    : ModelKind.METHOD;
            case CONSTRUCTOR -> ModelKind.CONSTRUCTOR;
            case FIELD -> ModelKind.FIELD;
            case PARAMETER -> ModelKind.PARAMETER;
            case ENUM_CONSTANT -> ModelKind.ENUM_CONSTANT;
            case RECORD_COMPONENT -> ModelKind.RECORD_COMPONENT;
            case TYPE_PARAMETER -> ModelKind.TYPE_PARAMETER;
            case PACKAGE -> ModelKind.PACKAGE;
            default -> null;
        });
    }

    @Override
    public Optional<Model> create(Element element) {
        Model model = switch (element.getKind()) {
            case CLASS -> AptClassModel.of((TypeElement) element);
            case INTERFACE -> AptInterfaceModel.of((TypeElement) element);
            case ENUM -> AptEnumModel.of((TypeElement) element);
            case RECORD -> AptRecordModel.of((TypeElement) element);
            case ANNOTATION_TYPE -> AptAnnotationTypeModel.of((TypeElement) element);
            case METHOD -> element.getEnclosingElement().getKind() == ElementKind.ANNOTATION_TYPE
                    ? ModelUtils.readAnnotationElement((ExecutableElement) element)
                    : AptExecutableModelReader.readMethod((ExecutableElement) element);
            case CONSTRUCTOR -> AptExecutableModelReader.readConstructor((ExecutableElement) element);
            case FIELD -> AptVariableModelReader.readField((VariableElement) element);
            case PARAMETER -> AptVariableModelReader.readParameter((VariableElement) element);
            case ENUM_CONSTANT -> ModelUtils.readEnumConstant((VariableElement) element);
            case RECORD_COMPONENT -> ModelUtils.readRecordComponent((RecordComponentElement) element);
            case TYPE_PARAMETER -> ModelUtils.readTypeParameter((TypeParameterElement) element);
            case PACKAGE -> AptPackageModel.of((PackageElement) element);
            default -> null;
        };
        return Optional.ofNullable(model);
    }

}
