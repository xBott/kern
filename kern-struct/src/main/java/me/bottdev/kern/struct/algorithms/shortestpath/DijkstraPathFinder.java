package me.bottdev.kern.struct.algorithms.shortestpath;

import me.bottdev.kern.struct.PathStructure;
import me.bottdev.kern.struct.paths.WeightedPath;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

/// Finds the shortest path using Dijkstra's algorithm. Weights must not be negative.
public class DijkstraPathFinder implements PathFinder {

    @Override
    public <N, T extends PathStructure<N>> Optional<WeightedPath<N>> find(T structure, N start, N target) {

        DijkstraState<N> state = initialize(start);

        run(structure, state, target);

        return buildResult(state, start, target);
    }

    private <N> DijkstraState<N> initialize(N start) {

        DijkstraState<N> state = DijkstraState.empty();
        state.updateDistance(start, 0.0);
        state.enqueue(start);

        return state;
    }

    private <N, T extends PathStructure<N>> void run(T structure, DijkstraState<N> state, N target) {

        while (state.hasNext()) {

            N current = state.next();

            if (state.isVisited(current)) {
                continue;
            }

            state.markVisited(current);

            if (current.equals(target)) {
                return;
            }

            for (N neighbor : structure.neighbors(current)) {

                double weight = structure.weightBetween(current, neighbor);
                if (!(weight >= 0)) throw new IllegalArgumentException(
                        "Weight between " + current + " and " + neighbor + " must not be negative or NaN: " + weight);

                double updatedDistance = state.distance(current) + weight;

                if (updatedDistance < state.distance(neighbor)) {
                    state.updateDistance(neighbor, updatedDistance);
                    state.updatePredecessor(neighbor, current);
                    state.enqueue(neighbor);
                }

            }

        }

    }

    private <N> Optional<WeightedPath<N>> buildResult(DijkstraState<N> state, N start, N target) {

        double distance = state.distance(target);
        if (distance == Double.POSITIVE_INFINITY) return Optional.empty();
        LinkedList<N> path = new LinkedList<>();

        for (N at = target; at != null; at = state.predecessor(at)) {
            path.addFirst(at);
        }

        return Optional.of(new WeightedPath<>(start, target, distance, List.copyOf(path)));
    }

}

