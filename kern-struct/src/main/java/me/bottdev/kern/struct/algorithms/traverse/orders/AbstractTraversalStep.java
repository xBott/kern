package me.bottdev.kern.struct.algorithms.traverse.orders;

import lombok.RequiredArgsConstructor;
import me.bottdev.kern.struct.NeighborProvider;
import me.bottdev.kern.struct.algorithms.traverse.TraversalStep;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
abstract class AbstractTraversalStep<N, T extends NeighborProvider<N>> implements TraversalStep<N, T> {

    private final T structure;
    private final Set<N> visited;
    private final N node;
    private final N parent;
    private final int depth;

    @Override
    public N node() { return node; }

    @Override
    public int depth() { return depth; }

    @Override
    public Optional<N> parent() { return Optional.ofNullable(parent); }

    @Override
    public Set<N> visited() { return Collections.unmodifiableSet(visited); }

    @Override
    public T structure() { return structure; }

}
