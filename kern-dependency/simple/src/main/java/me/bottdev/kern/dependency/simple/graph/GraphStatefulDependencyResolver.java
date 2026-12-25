package me.bottdev.kern.dependency.simple.graph;

import lombok.NonNull;
import me.bottdev.kern.commons.diagnostic.DiagnosticsBuilder;
import me.bottdev.kern.dependency.DependencyAware;
import me.bottdev.kern.dependency.DependencyDiagnostic;
import me.bottdev.kern.dependency.DependencyRequest;
import me.bottdev.kern.dependency.StatefulDependencyResolver;
import me.bottdev.kern.dependency.graph.AbstractGraphStatefulResolver;
import me.bottdev.kern.struct.algorithms.sort.TopologicalSorter;

import java.util.Collection;

/// Implementation of [StatefulDependencyResolver] that uses a graph and Topological Sort. Thread-safe.
public class GraphStatefulDependencyResolver<K, T extends DependencyAware<K>>
        extends AbstractGraphStatefulResolver<K, T, DependencyRequest<K>>
        implements StatefulDependencyResolver<K, T>
{

    public GraphStatefulDependencyResolver(@NonNull TopologicalSorter sorter) {
        super(sorter);
    }

    @Override
    protected Collection<DependencyRequest<K>> requestsOf(T dependent) {
        return dependent.getDependencies();
    }

    @Override
    protected boolean validate(
            K dependentKey,
            DependencyRequest<K> request,
            T dependency,
            DiagnosticsBuilder<DependencyDiagnostic> diagnosticsBuilder
    ) {
        return true;
    }

}
