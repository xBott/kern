package me.bottdev.kern.memory.pools;

import me.bottdev.kern.memory.DataBuffer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class SlabDataBufferPoolTest {

    private SlabDataBufferPool pool;

    @BeforeEach
    void setUp() {
        pool = SlabDataBufferPool.builder()
                .addTier(64,   4)
                .addTier(256,  4)
                .addTier(1024, 4)
                .direct(false)
                .build();
    }

    @AfterEach
    void tearDown() {
        pool.close();
    }

    // ------------------------------------------------------------------
    //  Simple Allocation
    // ------------------------------------------------------------------

    @Nested
    class Allocation {

        @Test
        void allocate_returnsNonNull() {
            DataBuffer buf = pool.allocate(64);
            assertThat(buf).isNotNull();
            buf.release();
        }

        @Test
        void allocate_selectsSmallestFittingTier() {
            DataBuffer buf = pool.allocate(1);
            assertThat(buf.capacity()).isEqualTo(64);
            buf.release();
        }

        @Test
        void allocate_selectsMediumTier() {
            DataBuffer buf = pool.allocate(100);
            assertThat(buf.capacity()).isEqualTo(256);
            buf.release();
        }

        @Test
        void allocate_selectsLargeTier() {
            DataBuffer buf = pool.allocate(300);
            assertThat(buf.capacity()).isEqualTo(1024);
            buf.release();
        }

        @Test
        void allocate_exactTierBoundary() {
            DataBuffer buf = pool.allocate(256);
            assertThat(buf.capacity()).isEqualTo(256);
            buf.release();
        }

        @Test
        void allocate_exceedsMaxTier_throws() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> pool.allocate(2048))
                    .withMessageContaining("exceeds the largest tier chunk size");
        }

        @Test
        void allocate_zeroCapacity_throws() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> pool.allocate(0))
                    .withMessageContaining("minCapacity must be > 0");
        }

        @Test
        void allocate_negativeCapacity_throws() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> pool.allocate(-1));
        }

        @Test
        void allocate_onClosedPool_throws() {
            pool.close();
            assertThatIllegalStateException()
                    .isThrownBy(() -> pool.allocate(64))
                    .withMessageContaining("Pool is closed");
        }

        @Test
        void allocate_bufferHasRefCountOne() {
            DataBuffer buf = pool.allocate(64);
            assertThat(buf.refCount()).isEqualTo(1);
            buf.release();
        }
    }

    // ------------------------------------------------------------------
    //  Pool release
    // ------------------------------------------------------------------

    @Nested
    class Recycle {

        @Test
        void release_decrementsActiveBuffers() {
            DataBuffer buf = pool.allocate(64);
            assertThat(pool.activeBuffers()).isEqualTo(1);
            buf.release();
            assertThat(pool.activeBuffers()).isZero();
        }

        @Test
        void release_allowsReuseOfChunk() {
            DataBuffer[] buffers = new DataBuffer[4];
            for (int i = 0; i < 4; i++) buffers[i] = pool.allocate(64);

            buffers[0].release();

            DataBuffer reused = pool.allocate(64);
            assertThat(pool.activeBuffers()).isEqualTo(4);
            reused.release();

            for (int i = 1; i < 4; i++) buffers[i].release();
        }

        @Test
        void release_clearsData_beforeReuse() {
            for (boolean direct : new boolean[]{false, true}) {
                SlabDataBufferPool single = SlabDataBufferPool.builder().addTier(64, 1).direct(direct).build();
                DataBuffer first = single.allocate(64);
                byte[] secret = new byte[64];
                java.util.Arrays.fill(secret, (byte) 7);
                first.writeBytes(secret);
                first.release();

                byte[] seen = new byte[64];
                single.allocate(64).readBytes(seen);
                assertThat(seen).containsOnly(0);
            }
        }
    }

    // ------------------------------------------------------------------
    //  Automatic scaling
    // ------------------------------------------------------------------

    @Nested
    class AutoGrow {

        @Test
        void growsAutomatically_whenTierExhausted() {
            DataBuffer[] buffers = new DataBuffer[5];
            for (int i = 0; i < 5; i++) {
                int finalI = i;
                assertThatCode(() -> buffers[finalI] = pool.allocate(64)).doesNotThrowAnyException();
            }
            assertThat(pool.activeBuffers()).isEqualTo(5);
            for (DataBuffer b : buffers) b.release();
        }

        @Test
        void grownPool_recyclesCorrectly() {
            DataBuffer[] buffers = new DataBuffer[5];
            for (int i = 0; i < 5; i++) buffers[i] = pool.allocate(64);
            for (DataBuffer b : buffers) b.release();

            assertThat(pool.activeBuffers()).isZero();
        }

        @Test
        void allocate_overMemoryLimit_throws_untilBufferIsReleased() {
            // room for the first slabs of both tiers and one more slab of 128 bytes
            SlabDataBufferPool limited = SlabDataBufferPool.builder()
                    .addTier(64, 2)
                    .addTier(256, 1)
                    .maxMemory(128 + 256 + 128)
                    .build();
            DataBuffer[] buffers = new DataBuffer[4];
            for (int i = 0; i < 4; i++) buffers[i] = limited.allocate(64);

            assertThatExceptionOfType(OutOfMemoryError.class)
                    .isThrownBy(() -> limited.allocate(64))
                    .withMessageContaining("memory limit");
            assertThat(limited.totalMemory()).isEqualTo(512);
            assertThat(limited.activeBuffers()).isEqualTo(4);

            buffers[0].release();
            assertThatCode(() -> limited.allocate(64)).doesNotThrowAnyException();
        }
    }

    // ------------------------------------------------------------------
    //  Metrics
    // ------------------------------------------------------------------

    @Nested
    class Metrics {

        @Test
        void activeBuffers_startsAtZero() {
            assertThat(pool.activeBuffers()).isZero();
        }

        @Test
        void activeBuffers_incrementsOnAllocate() {
            DataBuffer b1 = pool.allocate(64);
            DataBuffer b2 = pool.allocate(64);
            assertThat(pool.activeBuffers()).isEqualTo(2);
            b1.release();
            b2.release();
        }

        @Test
        void totalMemory_isPositive() {
            assertThat(pool.totalMemory()).isPositive();
        }

        @Test
        void usedMemory_increasesOnAllocate() {
            long before = pool.usedMemory();
            DataBuffer buf = pool.allocate(64);
            assertThat(pool.usedMemory()).isGreaterThan(before);
            buf.release();
        }

        @Test
        void usedMemory_decreasesOnRelease() {
            DataBuffer buf = pool.allocate(64);
            long withBuf = pool.usedMemory();
            buf.release();
            assertThat(pool.usedMemory()).isLessThan(withBuf);
        }

        @Test
        void freeMemory_equalsTotalMinusUsed() {
            DataBuffer buf = pool.allocate(64);
            assertThat(pool.freeMemory()).isEqualTo(pool.totalMemory() - pool.usedMemory());
            buf.release();
        }
    }

    // ------------------------------------------------------------------
    //  Builder
    // ------------------------------------------------------------------

    @Nested
    class BuilderTests {

        @Test
        void build_withNoTiers_throws() {
            assertThatIllegalStateException()
                    .isThrownBy(() -> SlabDataBufferPool.builder().build())
                    .withMessageContaining("At least one tier is required");
        }

        @Test
        void build_withDuplicateTierSize_throws() {
            assertThatIllegalStateException()
                    .isThrownBy(() -> SlabDataBufferPool.builder()
                            .addTier(64, 4)
                            .addTier(64, 8)
                            .build())
                    .withMessageContaining("Duplicate tier chunkSize");
        }

        @Test
        void build_sortsTiersRegardlessOfAddOrder() {
            SlabDataBufferPool unordered = SlabDataBufferPool.builder()
                    .addTier(1024, 4)
                    .addTier(64,   4)
                    .addTier(256,  4)
                    .build();

            DataBuffer buf = unordered.allocate(1);
            assertThat(buf.capacity()).isEqualTo(64);
            buf.release();
            unordered.close();
        }

        @Test
        void build_withMaxMemoryBelowInitialSize_throws() {
            assertThatIllegalStateException()
                    .isThrownBy(() -> SlabDataBufferPool.builder().addTier(64, 4).maxMemory(255).build())
                    .withMessageContaining("smaller than the initial size");
        }

        @Test
        void addTier_sizeOverflow_throws() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> SlabDataBufferPool.builder().addTier(1 << 20, 1 << 12));
        }

        @Test
        void addTier_zeroChunkSize_throws() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> SlabDataBufferPool.builder().addTier(0, 4));
        }

        @Test
        void addTier_zeroSlabChunks_throws() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> SlabDataBufferPool.builder().addTier(64, 0));
        }
    }

    // ------------------------------------------------------------------
    //  createDefault
    // ------------------------------------------------------------------

    @Nested
    class CreateDefault {

        @Test
        void createDefault_heap_allocatesCorrectly() {
            try (SlabDataBufferPool p = SlabDataBufferPool.createDefault(false)) {
                DataBuffer buf = p.allocate(4000);
                assertThat(buf.capacity()).isEqualTo(4096);
                buf.release();
                assertThat(p.activeBuffers()).isZero();
            }
        }

        @Test
        void createDefault_direct_allocatesCorrectly() {
            try (SlabDataBufferPool p = SlabDataBufferPool.createDefault(true)) {
                DataBuffer buf = p.allocate(64);
                assertThat(buf).isNotNull();
                buf.release();
            }
        }

        @Test
        void createDefault_totalMemory_matchesExpected() {
            try (SlabDataBufferPool p = SlabDataBufferPool.createDefault(false)) {
                // 64*256 + 256*128 + 1024*64 + 4096*32 + 16384*16
                long expected = 64L * 256 + 256L * 128 + 1024L * 64 + 4096L * 32 + 16384L * 16;
                assertThat(p.totalMemory()).isEqualTo(expected);
            }
        }
    }
}