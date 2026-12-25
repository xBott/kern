package me.bottdev.kern.struct.algorithms.mst;

import me.bottdev.kern.struct.graph.Graph;
import me.bottdev.kern.struct.graph.GraphBuilder;
import me.bottdev.kern.struct.graph.endpoints.Undirected;
import me.bottdev.kern.struct.graph.endpoints.Weighted;

import java.util.Optional;

public interface MstBuilder {

    /// Builds the minimum spanning tree of an undirected graph.
    ///
    /// @param graph source graph
    /// @param mstBuilder empty builder of the resulting tree
    /// @return the tree, or nothing if the graph is empty or not connected
    <N, E extends Undirected<N> & Weighted> Optional<Graph<N, E>> apply(
            Graph<N, E> graph,
            GraphBuilder<N, E> mstBuilder
    );

}
