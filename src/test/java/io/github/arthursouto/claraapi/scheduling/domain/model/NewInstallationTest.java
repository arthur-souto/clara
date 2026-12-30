package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.exceptions.InvalidInstallationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NewInstallationTest {

    @ParameterizedTest
    @CsvSource({"Ana,1,Rua,1800-01-01", "Ana,1,Rua,+999999-01-01"})
    void refusesWhatCannotBeStoredOrIsClearlyWrong(String name, String phone, String address, LocalDate date) {
        assertThatThrownBy(() -> new NewInstallation(name, phone, address, date, Shift.MORNING))
                .isInstanceOf(InvalidInstallationException.class);
    }

    @org.junit.jupiter.api.Test
    void refusesTheNulCharacter() {
        assertThatThrownBy(() -> new NewInstallation(
                "A" + (char) 0, "1", "Rua", LocalDate.of(2026, 12, 29), Shift.MORNING))
                .isInstanceOf(InvalidInstallationException.class);
    }
}
