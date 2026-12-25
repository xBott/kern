package me.bottdev.kern.struct.graph;

import me.bottdev.kern.struct.algorithms.shortestpath.DijkstraPathFinder;
import me.bottdev.kern.struct.graph.adjacency.AdjacencyListGraphBuilder;
import me.bottdev.kern.struct.graph.endpoints.WeightedDirected;
import me.bottdev.kern.struct.paths.WeightedPath;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Optional;
import java.util.Random;

import static org.assertj.core.api.Assertions.*;

class DijkstraRandomGraphTest {

    private final DijkstraPathFinder finder = new DijkstraPathFinder();

    private static double bellmanFord(double[][] weights, int start, int target) {
        double[] distances = new double[weights.length];
        Arrays.fill(distances, Double.POSITIVE_INFINITY);
        distances[start] = 0;
        for (int i = 0; i < weights.length; i++)
            for (int from = 0; from < weights.length; from++)
                for (int to = 0; to < weights.length; to++)
                    distances[to] = Math.min(distances[to], distances[from] + weights[from][to]);
        return distances[target];
    }

    @Test
    void find_onRandomGraphs_matchesBellmanFord() {

        Random random = new Random(42);
        int nodes = 12;

        for (int run = 0; run < 20_000; run++) {

            double[][] weights = new double[nodes][nodes];
            AdjacencyListGraphBuilder<Integer, WeightedDirected<Integer>> builder = new AdjacencyListGraphBuilder<>();
            for (int from = 0; from < nodes; from++) {
                builder.addNode(from);
                for (int to = 0; to < nodes; to++) {
                    weights[from][to] = Double.POSITIVE_INFINITY;
                    if (from == to || random.nextDouble() > 0.4) continue;
                    weights[from][to] = random.nextInt(100);
                    builder.addEdge(EndpointPairs.weightedDirected(from, to, weights[from][to]));
                }
            }

            Optional<WeightedPath<Integer>> path = finder.find(new GraphPathAdapter<>(builder.immutable()), 0, nodes - 1);

            assertThat(path.map(WeightedPath::distance).orElse(Double.POSITIVE_INFINITY)).as("graph %d", run).isEqualTo(bellmanFord(weights, 0, nodes - 1));

        }

    }

    @Test
    void find_negativeWeight_throws() {
        Graph<String, WeightedDirected<String>> graph = new AdjacencyListGraphBuilder<String, WeightedDirected<String>>()
                .addEdge(EndpointPairs.weightedDirected("A", "B", -1))
                .immutable();

        assertThatIllegalArgumentException()
                .isThrownBy(() -> finder.find(new GraphPathAdapter<>(graph), "A", "B"))
                .withMessageContaining("negative");
    }

    @Test
    void find_unreachableTarget_returnsNothing() {
        Graph<String, WeightedDirected<String>> graph = new AdjacencyListGraphBuilder<String, WeightedDirected<String>>()
                .addEdge(EndpointPairs.weightedDirected("A", "B", 1))
                .immutable();

        assertThat(finder.find(new GraphPathAdapter<>(graph), "B", "A")).isEmpty();
        assertThat(finder.find(new GraphPathAdapter<>(graph), "A", "missing")).isEmpty();
    }

}
