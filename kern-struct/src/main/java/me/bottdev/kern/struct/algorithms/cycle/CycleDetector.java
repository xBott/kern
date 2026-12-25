package me.bottdev.kern.struct.algorithms.cycle;

import me.bottdev.kern.struct.graph.Graph;
import me.bottdev.kern.struct.graph.endpoints.Directed;
import me.bottdev.kern.struct.paths.CyclePath;

import java.util.Optional;

public interface CycleDetector {

    /// Finds any cycle in a directed graph.
    ///
    /// @return path that starts and ends with the same node, or nothing if there are no cycles
    <N> Optional<CyclePath<N>> detect(Graph<N, ? extends Directed<N>> graph);

}
