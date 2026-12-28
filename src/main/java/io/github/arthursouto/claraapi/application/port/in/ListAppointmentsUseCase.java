package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.domain.model.ReportFilter;

import java.util.List;

public interface ListAppointmentsUseCase {

    List<ReportEntry> list(ReportFilter filter);
}
