package me.bottdev.kern.struct.graph;

import me.bottdev.kern.struct.graph.adjacency.AdjacencyListGraphBuilder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class ImmutableGraphConcurrencyTest {

    private static final int NODES = 500;
    private static final int THREADS = 8;

    private static Graph<Integer, EndpointPair<Integer>> ring() {
        AdjacencyListGraphBuilder<Integer, EndpointPair<Integer>> builder = new AdjacencyListGraphBuilder<>();
        for (int i = 0; i < NODES; i++) builder.addEdge(EndpointPairs.directed(i, (i + 1) % NODES));
        return builder.immutable();
    }

    @Test
    void reads_fromManyThreads_areConsistent() throws Exception {

        try (ExecutorService executor = Executors.newFixedThreadPool(THREADS)) {
            for (int run = 0; run < 100; run++) {

                Graph<Integer, EndpointPair<Integer>> graph = ring();
                CountDownLatch start = new CountDownLatch(1);
                List<Future<Integer>> futures = new ArrayList<>();

                for (int thread = 0; thread < THREADS; thread++) {
                    futures.add(executor.submit(() -> {
                        start.await();
                        int sum = graph.edgeCount();
                        for (int node : graph.nodes()) sum += graph.successors(node).size() + graph.degree(node);
                        return sum;
                    }));
                }

                start.countDown();
                for (Future<Integer> future : futures) assertThat(future.get()).isEqualTo(NODES * 4);

            }
        }

    }

}
