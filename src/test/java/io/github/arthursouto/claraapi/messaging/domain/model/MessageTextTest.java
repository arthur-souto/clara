package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.exceptions.InvalidMessageTextException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MessageTextTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsEmptyText(String value) {
        assertThatThrownBy(() -> new MessageText(value)).isInstanceOf(InvalidMessageTextException.class);
    }

    @Test
    void acceptsTextAtTheLimit() {
        assertThat(new MessageText("a".repeat(4096)).value()).hasSize(4096);
    }

    @Test
    void rejectsTextAboveTheLimit() {
        assertThatThrownBy(() -> new MessageText("a".repeat(4097))).isInstanceOf(InvalidMessageTextException.class);
    }

    @org.junit.jupiter.api.Test
    void dropsTheNulCharacter() {
        org.assertj.core.api.Assertions.assertThat(new MessageText("a\0b").value()).isEqualTo("ab");
    }
}
