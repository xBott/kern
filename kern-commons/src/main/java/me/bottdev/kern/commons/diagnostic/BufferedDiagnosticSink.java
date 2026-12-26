package me.bottdev.kern.commons.diagnostic;

import me.bottdev.kern.commons.buffer.ConcurrentRingBuffer;
import me.bottdev.kern.commons.buffer.RingBuffer;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;

/// A [DiagnosticSink] that keeps the latest diagnostics in memory.
/// Allows inspecting the current state (e.g., checking for errors) during accumulation.
///
/// When the buffer is full, new diagnostics overwrite the oldest ones. [#has(DiagnosticSeverity)] and
/// [#hasErrors()] still count the overwritten ones, [#getDiagnostics()] does not contain them.
/// Thread-safe.
public final class BufferedDiagnosticSink<D extends Diagnostic> implements DiagnosticSink<D> {

    private final Object lock = new Object();
    private final RingBuffer<D> buffer;
    /// Severities accepted since the last [#clear()].
    private final Set<DiagnosticSeverity> severities = EnumSet.noneOf(DiagnosticSeverity.class);
    private final Consumer<D> consumer;

    public BufferedDiagnosticSink(int capacity, Consumer<D> consumer) {
        this.buffer = new ConcurrentRingBuffer<>(capacity);
        this.consumer = consumer;
    }

    public BufferedDiagnosticSink(int capacity) {
        this(capacity, null);
    }

    @Override
    public void accept(D diagnostic) {
        synchronized (lock) {
            buffer.add(diagnostic);
            severities.add(diagnostic.severity());
        }
        if (consumer != null) consumer.accept(diagnostic);
    }

    /// @return A snapshot of the diagnostics that are still in the buffer.
    public Diagnostics<D> getDiagnostics() {
        return new ListDiagnostics<>(buffer.snapshot());
    }

    /// @return true if at least one diagnostic of the specified type was accepted since the last [#clear()].
    public boolean has(DiagnosticSeverity type) {
        synchronized (lock) {
            return severities.contains(type);
        }
    }

    /// @return true if at least one error was accepted since the last [#clear()].
    public boolean hasErrors() {
        return has(DiagnosticSeverity.ERROR);
    }

    /// Clears the accumulated diagnostics.
    public void clear() {
        synchronized (lock) {
            buffer.clear();
            severities.clear();
        }
    }

}
