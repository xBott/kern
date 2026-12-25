package me.bottdev.kern.dependency.versioned.graph;

import lombok.NonNull;
import me.bottdev.kern.commons.diagnostic.DiagnosticsBuilder;
import me.bottdev.kern.dependency.DependencyDiagnostic;
import me.bottdev.kern.dependency.graph.AbstractGraphStatefulResolver;
import me.bottdev.kern.dependency.versioned.StatefulVersionedDependencyResolver;
import me.bottdev.kern.dependency.versioned.VersionedDependencyAware;
import me.bottdev.kern.dependency.versioned.VersionedDependencyRequest;
import me.bottdev.kern.struct.algorithms.sort.TopologicalSorter;
import org.semver4j.Semver;

import java.util.Collection;

/// Implementation of [StatefulVersionedDependencyResolver] that uses a graph and Topological Sort. Thread-safe.
public class GraphStatefulVersionedDependencyResolver<K, T extends VersionedDependencyAware<K>>
        extends AbstractGraphStatefulResolver<K, T, VersionedDependencyRequest<K>>
        implements StatefulVersionedDependencyResolver<K, T>
{

    public GraphStatefulVersionedDependencyResolver(@NonNull TopologicalSorter sorter) {
        super(sorter);
    }

    @Override
    protected Collection<VersionedDependencyRequest<K>> requestsOf(T dependent) {
        return dependent.getVersionedDependencies();
    }

    @Override
    protected boolean validate(
            K dependentKey,
            VersionedDependencyRequest<K> request,
            T dependency,
            DiagnosticsBuilder<DependencyDiagnostic> diagnosticsBuilder
    ) {

        String versionRange = request.versionRange();
        String actualVersion = dependency.version();

        if (!Semver.isValid(actualVersion)) {
            diagnosticsBuilder.append(new DependencyDiagnostic.InvalidVersion<>(dependentKey, request.key(), actualVersion));
            return false;
        }

        if (!new Semver(actualVersion).satisfies(versionRange)) {
            diagnosticsBuilder.append(
                    new DependencyDiagnostic.VersionMismatch<>(dependentKey, request.key(), versionRange, actualVersion)
            );
            return false;
        }

        return true;
    }

}
