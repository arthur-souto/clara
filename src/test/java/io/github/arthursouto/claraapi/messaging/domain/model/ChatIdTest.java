package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.exceptions.InvalidChatIdException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChatIdTest {

    @Test
    void rejectsZero() {
        assertThatThrownBy(() -> new ChatId(0)).isInstanceOf(InvalidChatIdException.class);
    }

    @Test
    void acceptsPositiveAndNegativeIds() {
        assertThat(new ChatId(42).value()).isEqualTo(42);
        assertThat(new ChatId(-100123).value()).isEqualTo(-100123);
    }
}
