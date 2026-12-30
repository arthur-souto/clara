package io.github.arthursouto.claraapi.scheduling.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;

import java.util.List;

public interface ReportSource {

    /** The matching appointments by date and shift, no more than the limit. */
    List<ReportEntry> find(ReportFilter filter, int limit);
}
