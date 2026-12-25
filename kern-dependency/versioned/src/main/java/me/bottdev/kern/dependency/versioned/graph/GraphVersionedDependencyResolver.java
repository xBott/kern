package me.bottdev.kern.dependency.versioned.graph;

import lombok.NonNull;
import me.bottdev.kern.commons.wrapper.DiagnosticResult;
import me.bottdev.kern.dependency.DependencyDiagnostic;
import me.bottdev.kern.dependency.DependentContainer;
import me.bottdev.kern.dependency.ResolutionResult;
import me.bottdev.kern.dependency.versioned.VersionedDependencyAware;
import me.bottdev.kern.dependency.versioned.VersionedDependencyResolver;
import me.bottdev.kern.struct.algorithms.sort.TopologicalSorter;

/// Implementation of [VersionedDependencyResolver] that uses a graph and Topological Sort.
public class GraphVersionedDependencyResolver implements VersionedDependencyResolver {

    private final TopologicalSorter sorter;

    public GraphVersionedDependencyResolver(@NonNull TopologicalSorter sorter) {
        this.sorter = sorter;
    }

    @Override
    public <K, T extends VersionedDependencyAware<K>> DiagnosticResult<ResolutionResult<K, T>, DependencyDiagnostic> resolve(
            @NonNull DependentContainer<K, T> dependentContainer
    ) {
        return new GraphStatefulVersionedDependencyResolver<K, T>(sorter).resolveAndRemember(dependentContainer);
    }

}
