package me.bottdev.kern.struct.graph;

import me.bottdev.kern.struct.algorithms.mst.PrimMstBuilder;
import me.bottdev.kern.struct.graph.adjacency.AdjacencyListGraphBuilder;
import me.bottdev.kern.struct.graph.endpoints.WeightedUndirected;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PrimMstBuilderTest {

    private final PrimMstBuilder prim = new PrimMstBuilder();

    @Test
    void cheapestEdges_areSelected() {

        Graph<String, WeightedUndirected<String>> graph = new AdjacencyListGraphBuilder<String, WeightedUndirected<String>>()
                .addEdge(EndpointPairs.weightedUndirected("a", "b", 5))
                .addEdge(EndpointPairs.weightedUndirected("b", "c", 1))
                .addEdge(EndpointPairs.weightedUndirected("a", "c", 2))
                .immutable();

        assertThat(prim.apply(graph, new AdjacencyListGraphBuilder<>())).get()
                .extracting(Graph::edges).asInstanceOf(InstanceOfAssertFactories.COLLECTION)
                .containsExactlyInAnyOrder(
                        EndpointPairs.weightedUndirected("b", "c", 1), EndpointPairs.weightedUndirected("a", "c", 2));

    }

    @Test
    void singleNode_isKept() {

        Graph<String, WeightedUndirected<String>> graph =
                new AdjacencyListGraphBuilder<String, WeightedUndirected<String>>().addNode("a").immutable();

        assertThat(prim.apply(graph, new AdjacencyListGraphBuilder<>()).orElseThrow().nodes()).containsExactly("a");

    }

    @Test
    void disconnectedGraph_hasNoTree() {

        Graph<String, WeightedUndirected<String>> graph =
                new AdjacencyListGraphBuilder<String, WeightedUndirected<String>>().addNode("a").addNode("b").immutable();

        assertThat(prim.apply(graph, new AdjacencyListGraphBuilder<>())).isEmpty();

    }

}
