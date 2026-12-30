package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.exceptions.InvalidInvitationCodeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvitationCodeTest {

    @Test
    void acceptsTheCharactersAllowedByTelegram() {
        assertThat(new InvitationCode("aB3_-").value()).isEqualTo("aB3_-");
        assertThat(new InvitationCode("a".repeat(64)).value()).hasSize(64);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "abc def", "abc!", "código"})
    void rejectsInvalidCode(String value) {
        assertThatThrownBy(() -> new InvitationCode(value)).isInstanceOf(InvalidInvitationCodeException.class);
    }

    @Test
    void rejectsCodeLongerThanTheLimit() {
        assertThatThrownBy(() -> new InvitationCode("a".repeat(65)))
                .isInstanceOf(InvalidInvitationCodeException.class);
    }
}
