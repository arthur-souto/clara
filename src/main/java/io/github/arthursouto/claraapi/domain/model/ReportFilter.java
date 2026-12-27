package io.github.arthursouto.claraapi.domain.model;

import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;

import java.time.LocalDate;

/** Any of the fields may be null, meaning no restriction. The dates are inclusive. */
public record ReportFilter(LocalDate from, LocalDate to, AppointmentOutcome outcome) {

    public ReportFilter {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("The start date must not be after the end date");
        }
    }
}
