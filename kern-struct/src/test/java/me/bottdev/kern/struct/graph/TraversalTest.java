package me.bottdev.kern.struct.graph;

import me.bottdev.kern.struct.algorithms.traverse.TraversalStructureSelector;
import me.bottdev.kern.struct.algorithms.traverse.Traversals;
import me.bottdev.kern.struct.graph.adjacency.AdjacencyListGraphBuilder;
import me.bottdev.kern.struct.graph.endpoints.Directed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class TraversalTest {

    private static Graph<String, Directed<String>> graph(String... edges) {
        AdjacencyListGraphBuilder<String, Directed<String>> builder = new AdjacencyListGraphBuilder<>();
        for (String edge : edges) builder.addEdge(EndpointPairs.directed(edge.substring(0, 1), edge.substring(1)));
        return builder.immutable();
    }

    /// Returns visited nodes as `node`, `parent` and `depth`, for example `ba1`.
    private static List<String> visit(TraversalStructureSelector order, Graph<String, Directed<String>> graph) {
        return order.on(graph).from("a").stream()
                .map(step -> step.node() + step.parent().orElse("") + step.depth())
                .toList();
    }

    @Test
    void dfs_goesDeepFirst_inOrderOfNeighbors() {
        assertThat(visit(Traversals.dfsPreOrder(), graph("ab", "ac", "bd", "be", "cf")))
                .containsExactly("a0", "ba1", "db2", "eb2", "ca1", "fc2");
    }

    @Test
    void dfs_takesParentAndDepth_fromFirstVisit() {
        assertThat(visit(Traversals.dfsPreOrder(), graph("ab", "ac", "bc", "cd")))
                .containsExactly("a0", "ba1", "cb2", "dc3");
    }

    @Test
    void dfs_equalsRecursivePreOrder_onRandomGraphs() {

        Random random = new Random(1);
        for (int run = 0; run < 200; run++) {
            AdjacencyListGraphBuilder<Integer, Directed<Integer>> builder = new AdjacencyListGraphBuilder<>();
            for (int node = 0; node < 10; node++) builder.addNode(node);
            for (int edge = 0; edge < 20; edge++) {
                int from = random.nextInt(10);
                int to = random.nextInt(10);
                if (from != to) builder.addEdge(EndpointPairs.directed(from, to));
            }
            Graph<Integer, Directed<Integer>> graph = builder.immutable();

            List<Integer> expected = new ArrayList<>();
            visitRecursively(graph, 0, expected);

            assertThat(Traversals.dfsPreOrder().on(graph).from(0).stream().map(step -> step.node()).toList())
                    .isEqualTo(expected);
        }

    }

    private static void visitRecursively(Graph<Integer, Directed<Integer>> graph, int node, List<Integer> visited) {
        if (visited.contains(node)) return;
        visited.add(node);
        graph.successors(node).forEach(successor -> visitRecursively(graph, successor, visited));
    }

    @Test
    void bfs_goesLevelByLevel() {
        assertThat(visit(Traversals.bfs(), graph("ab", "ac", "bd", "cd", "de")))
                .containsExactly("a0", "ba1", "ca1", "db2", "ed3");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void skipSubtree_leavesOutNodesReachedOnlyThroughStep(boolean lookAhead) {

        Graph<String, Directed<String>> graph = graph("ab", "ac", "bd", "be", "ce", "ef");

        assertThat(visitSkipping(Traversals.dfsPreOrder(), graph, "b", lookAhead)).containsExactly("a", "b", "c", "e", "f");
        assertThat(visitSkipping(Traversals.bfs(), graph, "b", lookAhead)).containsExactly("a", "b", "c", "e", "f");
        assertThat(visitSkipping(Traversals.dfsPreOrder(), graph, "a", lookAhead)).containsExactly("a");
        assertThat(visitSkipping(Traversals.bfs(), graph, "a", lookAhead)).containsExactly("a");
        assertThat(visitSkipping(Traversals.dfsPreOrder(), graph, "f", lookAhead)).containsExactly("a", "b", "d", "e", "f", "c");

    }

    /// @param lookAhead whether to call `hasNext` before skipping
    private static List<String> visitSkipping(
            TraversalStructureSelector order, Graph<String, Directed<String>> graph, String skipped, boolean lookAhead
    ) {
        var iterator = order.on(graph).from("a").iterator();
        List<String> visited = new ArrayList<>();
        while (iterator.hasNext()) {
            var step = iterator.next();
            visited.add(step.node());
            if (lookAhead) iterator.hasNext();
            if (step.node().equals(skipped)) step.skipSubtree();
        }
        return visited;
    }

    @Test
    void skipSubtree_afterNextStep_hasNoEffect() {

        for (TraversalStructureSelector order : List.of(Traversals.dfsPreOrder(), Traversals.bfs())) {
            var iterator = order.on(graph("ab", "ac")).from("a").iterator();
            var first = iterator.next();
            iterator.next();
            first.skipSubtree();
            assertThat(iterator.next().node()).isEqualTo("c");
        }

    }

    @Test
    void stop_endsTraversal() {

        for (TraversalStructureSelector order : List.of(Traversals.dfsPreOrder(), Traversals.bfs())) {
            assertThat(order.on(graph("ab", "bc")).from("a").stream()
                    .peek(step -> { if (step.node().equals("b")) step.stop(); })
                    .map(step -> step.node())).containsExactly("a", "b");
        }

    }

    @Test
    void allowDuplicates_visitsEveryPath() {

        for (TraversalStructureSelector order : List.of(Traversals.dfsPreOrder(), Traversals.bfs())) {
            assertThat(order.on(graph("ab", "ac", "bd", "cd")).from("a").allowDuplicates(true).stream()
                    .map(step -> step.node())).containsExactlyInAnyOrder("a", "b", "c", "d", "d");
        }

    }

}
