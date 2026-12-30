package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;

import java.time.LocalDate;
import java.util.Set;

/**
 * Which appointments are wanted, on the screens and in the spreadsheet. A null field or an empty set or text
 * means no restriction; the dates are inclusive.
 *
 * @param linked       whether the customer can be reached by the bot
 * @param testCustomer whether the customer is marked as a test one
 * @param hideReplaced leaves out the reschedule requests that already became a new appointment
 */
public record ReportFilter(
        LocalDate from,
        LocalDate to,
        Set<AppointmentOutcome> outcomes,
        Shift shift,
        String text,
        Boolean linked,
        Boolean testCustomer,
        boolean hideReplaced,
        Dispatch dispatch) {

    private static final int MAX_TEXT = 100;

    public ReportFilter {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("The start date must not be after the end date");
        }
        outcomes = outcomes == null ? Set.of() : Set.copyOf(outcomes);
        text = text == null ? "" : text.strip();
        if (text.length() > MAX_TEXT) {
            throw new BusinessRuleException("The search text must have at most " + MAX_TEXT + " characters");
        }
    }

    public ReportFilter(LocalDate from, LocalDate to, AppointmentOutcome outcome) {
        this(from, to, outcome == null ? Set.of() : Set.of(outcome), null, null, null, null, false, null);
    }
}
