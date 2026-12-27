package io.github.arthursouto.claraapi.domain.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ConfirmationOptionTest {

    @ParameterizedTest
    @CsvSource({"1, CONFIRM", "2, RESCHEDULE", "' 3 ', CANCEL"})
    void readsTheOptionNumber(String text, ConfirmationOption expected) {
        assertThat(ConfirmationOption.from(new MessageText(text))).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"4", "12", "sim"})
    void doesNotUnderstandOtherTexts(String text) {
        assertThat(ConfirmationOption.from(new MessageText(text))).isEmpty();
    }
}
