package io.github.arthursouto.claraapi.reporting.application.usecase;

import io.github.arthursouto.claraapi.reporting.application.port.in.ExportAppointmentsUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.out.ReportSource;
import io.github.arthursouto.claraapi.reporting.application.port.out.ReportWriter;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;

import java.util.List;

public class ExportAppointmentsService implements ExportAppointmentsUseCase {

    /** The spreadsheet is built in memory, and running out of it stops the whole bot. */
    static final int MAX_ROWS = 20_000;

    private final ReportSource source;
    private final ReportWriter writer;

    public ExportAppointmentsService(ReportSource source, ReportWriter writer) {
        this.source = source;
        this.writer = writer;
    }

    @Override
    public byte[] export(ReportFilter filter) {
        return writer.write(list(filter), filter);
    }

    private List<ReportEntry> list(ReportFilter filter) {
        // One more than fits, to know that it does not fit without reading everything.
        List<ReportEntry> entries = source.find(filter, MAX_ROWS + 1);
        if (entries.size() > MAX_ROWS) {
            throw new BusinessRuleException("The report would have more than " + MAX_ROWS
                    + " appointments. Narrow the filters.");
        }
        return entries;
    }
}
