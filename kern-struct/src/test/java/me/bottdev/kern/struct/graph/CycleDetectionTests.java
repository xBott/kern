package me.bottdev.kern.struct.graph;

import me.bottdev.kern.struct.paths.CyclePath;
import me.bottdev.kern.struct.algorithms.cycle.SimpleCycleDetector;
import me.bottdev.kern.struct.graph.adjacency.AdjacencyListGraphBuilder;
import me.bottdev.kern.struct.graph.endpoints.Directed;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class CycleDetectionTests {

    private static SimpleCycleDetector simpleCycleDetector;

    @BeforeAll
    static void setUp() {
        simpleCycleDetector = new SimpleCycleDetector();
    }

    @Test
    public void testGraphSimpleCycleDetection() {

        System.out.println("Test graph simple cycle detection: ");

        Graph<String, Directed<String>> graph = new AdjacencyListGraphBuilder<String, Directed<String>>()
                .addNode("Node1")
                .addNode("Node2")
                .addNode("Node3")
                .addNode("Node4")
                .addNode("Node5")
                .addEdge(EndpointPairs.directed("Node1", "Node2"))
                .addEdge(EndpointPairs.directed("Node2", "Node3"))
                .addEdge(EndpointPairs.directed("Node3", "Node4"))
                .addEdge(EndpointPairs.directed("Node4", "Node5"))
                .addEdge(EndpointPairs.directed("Node5", "Node1"))
                .immutable();

        Assertions.assertNotNull(graph, "Graph should not be null");
        Assertions.assertEquals(5, graph.nodeCount(), "Graph should have 5 nodes");
        Assertions.assertEquals(5, graph.edgeCount(), "Graph should have 5 edges");

        //Test detect first
        Optional<CyclePath<String>> optional = simpleCycleDetector.detect(graph);
        Assertions.assertTrue(optional.isPresent(), "detect should be present");

        System.out.println(optional.get());

    }

    @Test
    void deepGraph_isChecked_withoutStackOverflow() {

        int size = 100_000;
        MutableGraph<Integer, Directed<Integer>> graph = new AdjacencyListGraphBuilder<Integer, Directed<Integer>>().mutable();
        for (int node = 0; node < size; node++) graph.addEdge(EndpointPairs.directed(node, node + 1));

        assertThat(simpleCycleDetector.detect(graph)).isEmpty();

        graph.addEdge(EndpointPairs.directed(size, size - 2));

        assertThat(simpleCycleDetector.detect(graph)).get()
                .extracting(CyclePath::nodes).isEqualTo(List.of(size - 2, size - 1, size, size - 2));

    }

    @Test
    void sharedNode_isNotCycle() {

        Graph<String, Directed<String>> graph = new AdjacencyListGraphBuilder<String, Directed<String>>()
                .addEdge(EndpointPairs.directed("a", "b"))
                .addEdge(EndpointPairs.directed("a", "c"))
                .addEdge(EndpointPairs.directed("b", "d"))
                .addEdge(EndpointPairs.directed("c", "d"))
                .immutable();

        assertThat(simpleCycleDetector.detect(graph)).isEmpty();

    }

    @Test
    void selfLoop_isCycle() {

        Graph<String, Directed<String>> graph = new AdjacencyListGraphBuilder<String, Directed<String>>()
                .allowsSelfLoops(true)
                .addEdge(EndpointPairs.directed("a", "b"))
                .addEdge(EndpointPairs.directed("b", "b"))
                .immutable();

        assertThat(simpleCycleDetector.detect(graph)).get().extracting(CyclePath::nodes).isEqualTo(List.of("b", "b"));

    }

}
