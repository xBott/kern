package me.bottdev.kern.dependency.graph;

import lombok.NonNull;
import me.bottdev.kern.commons.diagnostic.DiagnosticSeverity;
import me.bottdev.kern.commons.diagnostic.DiagnosticsBuilder;
import me.bottdev.kern.commons.diagnostic.ListDiagnostics;
import me.bottdev.kern.commons.wrapper.DiagnosticResult;
import me.bottdev.kern.dependency.*;
import me.bottdev.kern.struct.algorithms.sort.CircularDependencyException;
import me.bottdev.kern.struct.algorithms.sort.TopologicalSorter;
import me.bottdev.kern.struct.graph.EndpointPairs;
import me.bottdev.kern.struct.graph.Graph;
import me.bottdev.kern.struct.graph.MutableGraph;
import me.bottdev.kern.struct.graph.adjacency.AdjacencyListGraphBuilder;
import me.bottdev.kern.struct.graph.endpoints.Directed;

import java.util.Collection;
import java.util.List;

/// Resolves dependencies with a graph and Topological Sort, and remembers what is resolved.
/// The state changes only after a successful resolution.
///
/// @param <K> type of the key that identifies an object
/// @param <T> type of the resolved objects
/// @param <R> type of the requests that the objects declare
public abstract class AbstractGraphStatefulResolver<K, T extends DependencyAware<K>, R extends DependencyRequest<K>> {

    private final TopologicalSorter sorter;
    private final GraphDependencyResolverState<K, T> state = new GraphDependencyResolverState<>();

    protected AbstractGraphStatefulResolver(@NonNull TopologicalSorter sorter) {
        this.sorter = sorter;
    }

    /// Returns the requests of an object.
    protected abstract Collection<R> requestsOf(T dependent);

    /// Checks that a found dependency suits the request, and reports a diagnostic if it does not.
    ///
    /// @return whether the dependency suits the request
    protected abstract boolean validate(
            K dependentKey,
            R request,
            T dependency,
            DiagnosticsBuilder<DependencyDiagnostic> diagnosticsBuilder
    );

    public @NonNull DependencyResolverState<K, T> state() {
        return state;
    }

    public DiagnosticResult<ResolutionResult<K, T>, DependencyDiagnostic> resolveAndRemember(
            @NonNull DependentContainer<K, T> dependentContainer
    ) {
        synchronized (state) {
            return resolve(dependentContainer);
        }
    }

    private DiagnosticResult<ResolutionResult<K, T>, DependencyDiagnostic> resolve(DependentContainer<K, T> batch) {

        if (batch.isEmpty()) return DiagnosticResult.success(ResolutionResult.empty());

        DiagnosticsBuilder<DependencyDiagnostic> diagnosticsBuilder = ListDiagnostics.builder();

        for (K key : batch.keys()) {
            if (state.remembers(key)) diagnosticsBuilder.append(new DependencyDiagnostic.Duplicate<>(key));
        }
        if (diagnosticsBuilder.has(DiagnosticSeverity.ERROR)) {
            return DiagnosticResult.failure(diagnosticsBuilder.build());
        }

        Graph<K, Directed<K>> graph = buildGraph(batch, diagnosticsBuilder);
        if (diagnosticsBuilder.has(DiagnosticSeverity.ERROR)) {
            return DiagnosticResult.failure(diagnosticsBuilder.build());
        }

        try {
            List<List<T>> layers = sorter.sort(graph).layers().stream()
                    .map(layer -> layer.stream().filter(batch::contains).map(batch::get).toList())
                    .filter(layer -> !layer.isEmpty())
                    .toList();
            List<T> ordered = layers.stream().flatMap(Collection::stream).toList();

            state.commitAll(ordered);

            return DiagnosticResult.success(new ResolutionResult<>(ordered, layers));

        } catch (CircularDependencyException ex) {
            diagnosticsBuilder.append(new DependencyDiagnostic.Circular<>(ex.getCyclePath()));
            return DiagnosticResult.failure(diagnosticsBuilder.build());

        }

    }

    /// Builds a graph of the new and the committed objects. An edge goes from an object to the one that runs before it.
    private Graph<K, Directed<K>> buildGraph(
            DependentContainer<K, T> batch,
            DiagnosticsBuilder<DependencyDiagnostic> diagnosticsBuilder
    ) {

        // Allows self-loops, so that a self-dependency is found as a cycle instead of being rejected by the graph.
        MutableGraph<K, Directed<K>> graph = new AdjacencyListGraphBuilder<K, Directed<K>>()
                .allowsSelfLoops(true)
                .mutable();
        Collection<T> committed = state.committed();

        batch.keys().forEach(graph::addNode);
        committed.forEach(dependent -> graph.addNode(dependent.dependencyKey()));

        for (T dependent : batch.values()) addEdges(graph, dependent, true, batch, diagnosticsBuilder);
        for (T dependent : committed) addEdges(graph, dependent, false, batch, diagnosticsBuilder);

        return graph;
    }

    private void addEdges(
            MutableGraph<K, Directed<K>> graph,
            T dependent,
            boolean isNew,
            DependentContainer<K, T> batch,
            DiagnosticsBuilder<DependencyDiagnostic> diagnosticsBuilder
    ) {

        K dependentKey = dependent.dependencyKey();

        for (R request : requestsOf(dependent)) {

            K dependencyKey = request.key();
            boolean isNewDependency = batch.contains(dependencyKey);
            T dependency = isNewDependency ? batch.get(dependencyKey) : state.get(dependencyKey);

            if (dependency == null) {
                if (isNew && request.link() == DependencyLink.REQUIRED) {
                    diagnosticsBuilder.append(new DependencyDiagnostic.Missing<>(dependentKey, dependencyKey));
                }
                continue;
            }

            // Requests between committed objects were checked when the objects were resolved.
            boolean isChecked = !isNew && !isNewDependency;
            if (!isChecked && !validate(dependentKey, request, dependency, diagnosticsBuilder)) continue;

            graph.addEdgeIfAbsent(switch (request.order()) {
                case AFTER -> EndpointPairs.directed(dependentKey, dependencyKey);
                case BEFORE -> EndpointPairs.directed(dependencyKey, dependentKey);
            });

        }

    }

}
