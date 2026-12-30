package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
/** One page of the appointments that match the filter. */
public record AppointmentSearch(ReportFilter filter, PageQuery page) {
}
