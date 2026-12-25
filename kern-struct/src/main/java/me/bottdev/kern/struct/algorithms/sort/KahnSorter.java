package me.bottdev.kern.struct.algorithms.sort;

import lombok.RequiredArgsConstructor;
import me.bottdev.kern.struct.algorithms.cycle.CycleDetector;
import me.bottdev.kern.struct.graph.Graph;
import me.bottdev.kern.struct.graph.endpoints.Directed;
import me.bottdev.kern.struct.paths.CyclePath;

import java.util.*;

@RequiredArgsConstructor
public class KahnSorter implements TopologicalSorter {

    private final CycleDetector cycleDetector;


    @Override
    public <N> TopologicalSortResult<N> sort(Graph<N, ? extends Directed<N>> graph)
            throws CircularDependencyException
    {

        TopologicalSortResult.Builder<N> resultBuilder = TopologicalSortResult.builder();

        int processed = 0;
        int size = graph.nodeCount();

        Map<N, Integer> remainingDependencies = new HashMap<>();
        Queue<N> ready = new ArrayDeque<>();

        graph.nodes().forEach(node -> {

            int outDegree = graph.successors(node).size();
            remainingDependencies.put(node, outDegree);
            if (outDegree == 0) {
                ready.add(node);
            }

        });

        while (!ready.isEmpty()) {

            List<N> layer = new ArrayList<>(ready);
            ready.clear();
            resultBuilder.layer(layer);
            processed += layer.size();

            for (N node : layer) {
                for (N successor : graph.predecessors(node)) {
                    int newOutDegree = remainingDependencies.merge(successor, -1, Integer::sum);
                    if  (newOutDegree == 0) {
                        ready.add(successor);
                    }
                }
            }

        }

        if (processed != size) {
            CyclePath<N> path = cycleDetector.detect(graph).orElseThrow(() -> new IllegalStateException(
                    "Only " + resultBuilder.build().ordered().size() + " of " + size
                            + " nodes were sorted, but the cycle detector found no cycle"));
            throw new CircularDependencyException(path, "Circular dependency is found in the graph: " + path);
        }

        return resultBuilder.build();

    }

}
