package me.bottdev.kern.struct.graph;

import me.bottdev.kern.struct.graph.adjacency.AdjacencyListGraphBuilder;
import me.bottdev.kern.struct.graph.endpoints.Directed;
import me.bottdev.kern.struct.graph.endpoints.WeightedDirected;
import me.bottdev.kern.struct.graph.endpoints.WeightedUndirected;
import me.bottdev.kern.struct.graph.exceptions.GraphParallelEdgeException;
import me.bottdev.kern.struct.graph.exceptions.GraphSelfLoopException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class ParallelEdgeTests {

    /// Edge that is equal only to itself, so parallel ones are not merged by a set.
    private static final class NamedEdge extends Directed<String> {

        NamedEdge(String source, String target) { super(source, target); }

        @Override public boolean equals(Object other) { return this == other; }
        @Override public int hashCode() { return System.identityHashCode(this); }

    }

    private static MutableGraph<String, EndpointPair<String>> mutable() {
        return new AdjacencyListGraphBuilder<String, EndpointPair<String>>().mutable();
    }

    @Test
    void hasEdgeConnecting_directed_respectsDirection() {
        MutableGraph<String, EndpointPair<String>> graph = mutable();
        graph.addEdge(EndpointPairs.directed("A", "B"));

        assertThat(graph.hasEdgeConnecting("A", "B")).isTrue();
        assertThat(graph.hasEdgeConnecting("B", "A")).isFalse();
        assertThat(graph.hasEdgeConnecting("A", "A")).isFalse();
    }

    @Test
    void hasEdgeConnecting_undirected_ignoresDirection() {
        MutableGraph<String, EndpointPair<String>> graph = mutable();
        graph.addEdge(EndpointPairs.undirected("A", "B"));

        assertThat(graph.hasEdgeConnecting("A", "B")).isTrue();
        assertThat(graph.hasEdgeConnecting("B", "A")).isTrue();
        assertThat(graph.hasEdgeConnecting("A", "A")).isFalse();
        assertThat(graph.edgesConnecting("A", "A")).isEmpty();
    }

    @Test
    void addEdge_parallel_throws() {
        MutableGraph<String, WeightedDirected<String>> graph =
                new AdjacencyListGraphBuilder<String, WeightedDirected<String>>().mutable();
        graph.addEdge(EndpointPairs.weightedDirected("A", "B", 1));

        assertThatExceptionOfType(GraphParallelEdgeException.class)
                .isThrownBy(() -> graph.addEdge(EndpointPairs.weightedDirected("A", "B", 2)));
        assertThatCode(() -> graph.addEdge(EndpointPairs.weightedDirected("B", "A", 2))).doesNotThrowAnyException();
        assertThat(graph.edgeCount()).isEqualTo(2);
    }

    @Test
    void addEdge_parallelAllowed_keepsBoth() {
        MutableGraph<String, NamedEdge> graph =
                new AdjacencyListGraphBuilder<String, NamedEdge>().allowsParallelEdges(true).mutable();
        graph.addEdge(new NamedEdge("A", "B"));
        graph.addEdge(new NamedEdge("A", "B"));

        assertThat(graph.edgesConnecting("A", "B")).hasSize(2);
    }

    @Test
    void addAllEdges_oppositeDirections_areNotParallel() {
        MutableGraph<String, EndpointPair<String>> graph = mutable();

        assertThat(graph.addAllEdges(List.of(
                EndpointPairs.directed("A", "B"),
                EndpointPairs.directed("B", "A")
        ))).isEqualTo(2);

        assertThatExceptionOfType(GraphParallelEdgeException.class).isThrownBy(() -> graph.addAllEdges(List.of(
                EndpointPairs.undirected("C", "D"),
                EndpointPairs.undirected("D", "C")
        )));
    }

    @Test
    void replaceEdge_rejectedReplacement_keepsOldEdge() {
        MutableGraph<String, EndpointPair<String>> graph = mutable();
        graph.addEdge(EndpointPairs.directed("A", "B"));
        graph.addEdge(EndpointPairs.directed("C", "D"));

        assertThatExceptionOfType(GraphParallelEdgeException.class).isThrownBy(() ->
                graph.replaceEdge(EndpointPairs.directed("A", "B"), EndpointPairs.directed("C", "D")));
        assertThat(graph.hasEdgeConnecting("A", "B")).isTrue();
    }

    @Test
    void builder_appliesSameRules() {
        assertThatExceptionOfType(GraphParallelEdgeException.class).isThrownBy(() ->
                new AdjacencyListGraphBuilder<String, NamedEdge>()
                        .addEdge(new NamedEdge("A", "B"))
                        .addEdge(new NamedEdge("A", "B"))
                        .immutable());
        assertThatExceptionOfType(GraphSelfLoopException.class).isThrownBy(() ->
                new AdjacencyListGraphBuilder<String, EndpointPair<String>>()
                        .addEdge(EndpointPairs.directed("A", "A"))
                        .immutable());
    }

    @Test
    void builder_mergesEqualEdges() {
        Graph<String, WeightedUndirected<String>> graph = new AdjacencyListGraphBuilder<String, WeightedUndirected<String>>()
                .addEdge(EndpointPairs.weightedUndirected("A", "B", 1))
                .addEdge(EndpointPairs.weightedUndirected("B", "A", 1))
                .immutable();

        assertThat(graph.edgeCount()).isEqualTo(1);
    }

    @Test
    void selfLoop_nextToUndirectedEdge_isNotParallel() {
        MutableGraph<String, EndpointPair<String>> graph =
                new AdjacencyListGraphBuilder<String, EndpointPair<String>>().allowsSelfLoops(true).mutable();
        graph.addEdge(EndpointPairs.undirected("A", "B"));

        assertThatCode(() -> graph.addEdge(EndpointPairs.undirected("A", "A"))).doesNotThrowAnyException();
    }

}
