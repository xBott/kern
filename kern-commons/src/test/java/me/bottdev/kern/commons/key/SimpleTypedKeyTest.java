package me.bottdev.kern.commons.key;

import me.bottdev.kern.commons.registry.types.SimpleTypedKeyRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SuppressWarnings({"rawtypes", "unchecked"})
class SimpleTypedKeyTest {

    @Test
    void registry_returnsImplementation_registeredUnderInterface() {

        SimpleTypedKeyRegistry<Object> registry = new SimpleTypedKeyRegistry<>();
        TypedKey<List> key = SimpleTypedKey.of(List.class);
        List<String> value = new ArrayList<>();

        registry.register(key, value);

        assertThat(registry.get(key)).isSameAs(value);
        assertThat(registry.find(key)).containsSame(value);

    }

    @Test
    void cast_wrongType_throws() {
        assertThatExceptionOfType(ClassCastException.class)
                .isThrownBy(() -> SimpleTypedKey.of(List.class).cast("text"))
                .withMessageContaining("java.util.List");
    }

    @Test
    void registry_rejectsValueOfWrongType_whenRegistering() {

        SimpleTypedKeyRegistry<Object> registry = new SimpleTypedKeyRegistry<>();
        TypedKey rawKey = SimpleTypedKey.of(List.class);

        assertThatExceptionOfType(ClassCastException.class).isThrownBy(() -> registry.register(rawKey, "text"));
        assertThatExceptionOfType(ClassCastException.class).isThrownBy(() -> registry.registerOrReplace(rawKey, "text"));
        assertThatExceptionOfType(ClassCastException.class).isThrownBy(() -> registry.registerIfAbsent(rawKey, _ -> "text"));
        assertThat(registry.size()).isZero();

    }

}
