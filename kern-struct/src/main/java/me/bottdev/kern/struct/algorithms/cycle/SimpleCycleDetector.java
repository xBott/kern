package me.bottdev.kern.struct.algorithms.cycle;

import me.bottdev.kern.struct.graph.Graph;
import me.bottdev.kern.struct.graph.endpoints.Directed;
import me.bottdev.kern.struct.paths.CyclePath;

import java.util.*;

/// Finds cycles with a depth-first search. Does not use recursion, so the depth of the graph is not limited.
public class SimpleCycleDetector implements CycleDetector {

    @Override
    public <N> Optional<CyclePath<N>> detect(Graph<N, ? extends Directed<N>> graph) {

        Set<N> visited = new HashSet<>();

        for (N node : graph.nodes()) {
            Optional<CyclePath<N>> cycle = detectFrom(graph, node, visited);
            if (cycle.isPresent()) return cycle;
        }

        return Optional.empty();
    }

    private <N> Optional<CyclePath<N>> detectFrom(Graph<N, ? extends Directed<N>> graph, N start, Set<N> visited) {

        if (!visited.add(start)) return Optional.empty();

        // Nodes between the start and the current one, each with its remaining successors.
        SequencedMap<N, Iterator<N>> path = new LinkedHashMap<>();
        path.put(start, graph.successors(start).iterator());

        while (!path.isEmpty()) {
            Iterator<N> successors = path.lastEntry().getValue();

            if (!successors.hasNext()) {
                path.pollLastEntry();
                continue;
            }

            N successor = successors.next();
            if (path.containsKey(successor)) {
                List<N> nodes = new ArrayList<>(path.keySet());
                List<N> cycle = new ArrayList<>(nodes.subList(nodes.indexOf(successor), nodes.size()));
                cycle.add(successor);
                return Optional.of(new CyclePath<>(cycle));
            }
            if (visited.add(successor)) path.put(successor, graph.successors(successor).iterator());
        }

        return Optional.empty();
    }

}
