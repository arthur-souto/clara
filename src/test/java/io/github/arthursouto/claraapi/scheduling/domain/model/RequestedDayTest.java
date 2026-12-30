package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class RequestedDayTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

    @ParameterizedTest
    @CsvSource({"hoje,2026-12-27", "Amanhã,2026-12-28", "29/12,2026-12-29", "5/1,2027-01-05",
            "dia 05/01,2027-01-05", "05/01/2027,2027-01-05"})
    void readsTheDay(String text, LocalDate expected) {
        assertThat(RequestedDay.from(new MessageText(text), TODAY)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"26/12", "31/02", "05/01/2026", "01/07", "29/13", "99/99", "quinta", "1", "29-12"})
    void rejectsWhatIsNotAComingDay(String text) {
        assertThat(RequestedDay.from(new MessageText(text), TODAY)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"20/12,PAST", "26/12,PAST", "05/01/2026,PAST", "01/06/2027,TOO_FAR", "31/02,UNREADABLE",
            "quinta,UNREADABLE"})
    void tellsWhyTheDayWasRejected(String text, RequestedDay.Problem expected) {
        assertThat(RequestedDay.problemWith(new MessageText(text), TODAY)).isEqualTo(expected);
    }

    @Test
    void readsTheShift() {
        assertThat(RequestedShift.from(new MessageText(" Manhã "))).contains(Shift.MORNING);
        assertThat(RequestedShift.from(new MessageText("2"))).contains(Shift.AFTERNOON);
        assertThat(RequestedShift.from(new MessageText("noite"))).isEmpty();
    }
}
