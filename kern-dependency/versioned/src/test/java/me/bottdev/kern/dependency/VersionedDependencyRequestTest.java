package me.bottdev.kern.dependency;

import me.bottdev.kern.dependency.versioned.VersionedDependencyRequest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VersionedDependencyRequestTest {

    private static VersionedDependencyRequest<String> request(String range) {
        return new VersionedDependencyRequest<>("a", DependencyLink.REQUIRED, DependOrder.AFTER, range);
    }

    @ParameterizedTest
    @ValueSource(strings = {"not a range", ">=a.b.c", "^", "1.2.3.4", ">=1.0.0,<2.0.0", "foo || 1.0.0", "1.0.0 || foo", "[1.0,2.0)"})
    void invalidRange_isRejected(String range) {
        assertThatThrownBy(() -> request(range)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining(range);
    }

    @ParameterizedTest
    @ValueSource(strings = {"*", "", "1", "1.x", "^1.2", "~1.2.3", ">=1 <2", "1.0.0 - 2.0.0", "1.0.0 || >=2.0.0", "=1.0.0", ">= 1.0.0", ">=1.0.0-beta.1", "[1.0,2.0]"})
    void validRange_isAccepted(String range) {
        assertThatCode(() -> request(range)).doesNotThrowAnyException();
    }

}
