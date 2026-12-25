package me.bottdev.kern.dependency.simple.graph;

import lombok.NonNull;
import me.bottdev.kern.commons.wrapper.DiagnosticResult;
import me.bottdev.kern.dependency.*;
import me.bottdev.kern.struct.algorithms.sort.TopologicalSorter;

/// Implementation of [DependencyResolver] that uses a graph and Topological Sort.
public class GraphDependencyResolver implements DependencyResolver {

    private final TopologicalSorter sorter;

    public GraphDependencyResolver(@NonNull TopologicalSorter sorter) {
        this.sorter = sorter;
    }

    @Override
    public <K, T extends DependencyAware<K>> DiagnosticResult<ResolutionResult<K, T>, DependencyDiagnostic> resolve(
            @NonNull DependentContainer<K, T> dependentContainer
    ) {
        return new GraphStatefulDependencyResolver<K, T>(sorter).resolveAndRemember(dependentContainer);
    }

}
