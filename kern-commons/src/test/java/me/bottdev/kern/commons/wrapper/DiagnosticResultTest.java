package me.bottdev.kern.commons.wrapper;

import me.bottdev.kern.commons.diagnostic.TestDiagnostic;
import me.bottdev.kern.commons.diagnostic.exceptions.DiagnosticException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class DiagnosticResultTest {

    @Test
    void missingDiagnostics_areAllowed() {

        assertThat(DiagnosticResult.<String, TestDiagnostic>success("value", null).unwrapOrThrow()).isEqualTo("value");

        DiagnosticResult<String, TestDiagnostic> failure = DiagnosticResult.failure(null);
        DiagnosticException exception = catchThrowableOfType(DiagnosticException.class, failure::unwrapOrThrow);

        assertThat(exception.getDiagnostics().isEmpty()).isTrue();

    }

}
