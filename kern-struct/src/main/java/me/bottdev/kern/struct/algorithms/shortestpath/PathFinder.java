package me.bottdev.kern.struct.algorithms.shortestpath;

import me.bottdev.kern.struct.PathStructure;
import me.bottdev.kern.struct.paths.WeightedPath;

import java.util.Optional;

public interface PathFinder {

    /// Finds the shortest path between two nodes.
    ///
    /// @return the path, or nothing if the target cannot be reached
    <N, T extends PathStructure<N>> Optional<WeightedPath<N>> find(T structure, N start, N target);

}
