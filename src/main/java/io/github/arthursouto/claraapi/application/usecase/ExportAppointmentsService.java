package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.ExportAppointmentsUseCase;
import io.github.arthursouto.claraapi.application.port.in.ListAppointmentsUseCase;
import io.github.arthursouto.claraapi.application.port.out.ReportSource;
import io.github.arthursouto.claraapi.application.port.out.ReportWriter;
import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.domain.model.ReportFilter;

import java.util.List;

public class ExportAppointmentsService implements ExportAppointmentsUseCase, ListAppointmentsUseCase {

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

    @Override
    public List<ReportEntry> list(ReportFilter filter) {
        List<ReportEntry> entries = source.findBetween(filter.from(), filter.to()).stream()
                .filter(entry -> filter.outcome() == null || entry.outcome() == filter.outcome())
                .toList();
        if (entries.size() > MAX_ROWS) {
            throw new BusinessRuleException("The report would have " + entries.size() + " appointments, more than "
                    + MAX_ROWS + ". Narrow the period with 'from' and 'to'.");
        }
        return entries;
    }
}
