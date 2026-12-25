package me.bottdev.kern.struct.algorithms.traverse.orders;

import me.bottdev.kern.struct.NeighborProvider;
import me.bottdev.kern.struct.algorithms.traverse.TraversalIterator;
import me.bottdev.kern.struct.algorithms.traverse.TraversalOrder;

import java.util.*;

/// Depth-first pre-order: a node comes before the nodes reached through it,
/// and neighbors come in the order the structure returns them.
public class DfsTraversalOrder implements TraversalOrder {

    @Override
    public <N, T extends NeighborProvider<N>> TraversalIterator<N, T> createIterator(
            T structure,
            N start,
            boolean allowDuplicates
    ) {
        return new DfsIterator<>(structure, start, allowDuplicates);
    }

    private static class DfsIterator<N, T extends NeighborProvider<N>> implements TraversalIterator<N, T> {

        private final T structure;
        private final boolean allowDuplicates;
        private final Set<N> visited = new HashSet<>();

        /// Steps between the start node and the current one, each with its remaining neighbors.
        private final Deque<Frame> frames = new ArrayDeque<>();
        private DfsStep current;
        /// Whether the neighbors of the current step are not read yet. They are read only when
        /// the next step is needed, so that the caller can skip them.
        private boolean pending;
        /// Next step, if it is already found.
        private DfsStep upcoming;

        DfsIterator(T structure, N start, boolean allowDuplicates) {
            this.structure = structure;
            this.allowDuplicates = allowDuplicates;
            this.upcoming = new DfsStep(start, null, 0);
        }

        @Override
        public boolean hasNext() {
            if (upcoming == null) upcoming = findNext();
            return upcoming != null;
        }

        @Override
        public DfsStep next() {
            if (!hasNext()) throw new NoSuchElementException();

            current = upcoming;
            upcoming = null;
            pending = true;
            visited.add(current.node());

            return current;
        }

        private DfsStep findNext() {

            if (pending) {
                frames.push(new Frame(current, structure.neighbors(current.node()).iterator()));
                pending = false;
            }

            while (!frames.isEmpty()) {
                Frame frame = frames.peek();
                while (frame.neighbors.hasNext()) {
                    N neighbor = frame.neighbors.next();
                    if (allowDuplicates || !visited.contains(neighbor)) {
                        return new DfsStep(neighbor, frame.step.node(), frame.step.depth() + 1);
                    }
                }
                frames.pop();
            }

            return null;
        }

        private void skip(DfsStep step) {

            if (step != current) return;
            pending = false;

            // The first neighbor is already taken, because hasNext() was called after the step.
            if (!frames.isEmpty() && frames.peek().step == step) {
                frames.pop();
                upcoming = null;
            }
        }

        private class Frame {

            private final DfsStep step;
            private final Iterator<N> neighbors;

            Frame(DfsStep step, Iterator<N> neighbors) {
                this.step = step;
                this.neighbors = neighbors;
            }

        }

        private class DfsStep extends AbstractTraversalStep<N, T> {

            DfsStep(N node, N parent, int depth) {
                super(structure, visited, node, parent, depth);
            }

            @Override
            public void skipSubtree() {
                skip(this);
            }

            @Override
            public void stop() {
                frames.clear();
                pending = false;
                upcoming = null;
            }

        }

    }

}
