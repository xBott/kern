package me.bottdev.kern.struct.algorithms.traverse;

import me.bottdev.kern.struct.NeighborProvider;

import java.util.Optional;
import java.util.Set;

/// Visited node of a traversal.
public interface TraversalStep<N, T extends NeighborProvider<N>> {

    /// Returns the number of edges between the start node and this one along the traversal.
    int depth();
    N node();
    /// Returns the node this one was reached from, or nothing for the start node.
    Optional<N> parent();
    /// Returns a live view of the nodes visited so far, including this one.
    Set<N> visited();
    T structure();

    /// Leaves out the nodes that would be reached through this one. They are still visited
    /// if another path leads to them. Has no effect after the next step is taken.
    void skipSubtree();

    /// Ends the traversal.
    void stop();

}
