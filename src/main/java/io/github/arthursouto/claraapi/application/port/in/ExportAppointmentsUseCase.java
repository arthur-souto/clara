package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.ReportFilter;

public interface ExportAppointmentsUseCase {

    /** The report as a spreadsheet file. */
    byte[] export(ReportFilter filter);
}
