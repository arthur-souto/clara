package io.github.arthursouto.claraapi.domain.model;

import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.exceptions.InvalidInstallationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InstallationTest {

    private static final InvitationCode CODE = new InvitationCode("abc");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 29);

    private final Installation installation = new Installation(CODE, "Ana", DATE, Shift.MORNING, null);

    @Test
    void linksToAChat() {
        assertThat(installation.linkTo(new ChatId(5)).chatId()).isEqualTo(new ChatId(5));
    }

    @Test
    void acceptsTheSameChatAgain() {
        Installation linked = installation.linkTo(new ChatId(5));

        assertThat(linked.linkTo(new ChatId(5))).isEqualTo(linked);
    }

    @Test
    void rejectsAnotherChat() {
        Installation linked = installation.linkTo(new ChatId(5));

        assertThatThrownBy(() -> linked.linkTo(new ChatId(6))).isInstanceOf(ConflictException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void rejectsEmptyCustomerName(String name) {
        assertThatThrownBy(() -> new Installation(CODE, name, DATE, Shift.MORNING, null))
                .isInstanceOf(InvalidInstallationException.class);
    }
}
