package me.bottdev.kern.struct.algorithms.traverse.orders;

import me.bottdev.kern.struct.NeighborProvider;
import me.bottdev.kern.struct.algorithms.traverse.TraversalIterator;
import me.bottdev.kern.struct.algorithms.traverse.TraversalOrder;

import java.util.*;

/// Breadth-first order: nodes closer to the start come first.
public class BfsTraversalOrder implements TraversalOrder {

    @Override
    public <N, T extends NeighborProvider<N>> TraversalIterator<N, T> createIterator(
            T structure,
            N start,
            boolean allowDuplicates
    ) {
        return new BfsIterator<>(structure, start, allowDuplicates);
    }

    private static class BfsIterator<N, T extends NeighborProvider<N>> implements TraversalIterator<N, T> {

        private final T structure;
        private final boolean allowDuplicates;
        private final Deque<BfsStep> queue = new ArrayDeque<>();
        private final Set<N> discovered = new HashSet<>();
        private final Set<N> visited = new HashSet<>();

        private BfsStep current;
        /// Whether the neighbors of the current step are not queued yet. They are queued only when
        /// the next step is needed, so that the caller can skip them.
        private boolean pending;

        BfsIterator(T structure, N start, boolean allowDuplicates) {
            this.structure = structure;
            this.allowDuplicates = allowDuplicates;
            discovered.add(start);
            queue.add(new BfsStep(start, null, 0));
        }

        @Override
        public boolean hasNext() {
            expand();
            return !queue.isEmpty();
        }

        @Override
        public BfsStep next() {
            if (!hasNext()) throw new NoSuchElementException();

            current = queue.poll();
            visited.add(current.node());
            pending = true;

            return current;
        }

        private void expand() {
            if (!pending) return;
            pending = false;

            for (N neighbor : structure.neighbors(current.node())) {
                if (discovered.add(neighbor) || allowDuplicates) {
                    queue.add(new BfsStep(neighbor, current, current.depth() + 1));
                }
            }
        }

        private void skip(BfsStep step) {

            if (step != current) return;
            pending = false;

            // The neighbors are already queued if hasNext() was called after the step.
            queue.removeIf(queued -> {
                if (queued.origin != step) return false;
                if (!visited.contains(queued.node())) discovered.remove(queued.node());
                return true;
            });
        }

        private class BfsStep extends AbstractTraversalStep<N, T> {

            private final BfsStep origin;

            BfsStep(N node, BfsStep origin, int depth) {
                super(structure, visited, node, origin == null ? null : origin.node(), depth);
                this.origin = origin;
            }

            @Override
            public void skipSubtree() {
                skip(this);
            }

            @Override
            public void stop() {
                queue.clear();
                pending = false;
            }

        }

    }

}
