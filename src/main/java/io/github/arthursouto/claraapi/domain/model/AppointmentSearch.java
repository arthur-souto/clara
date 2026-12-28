package io.github.arthursouto.claraapi.domain.model;

/** One page of the appointments that match the filter. */
public record AppointmentSearch(ReportFilter filter, PageQuery page) {
}
