package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.domain.model.ReportEntry;

import java.util.List;

public interface ReportSource {

    /** The matching appointments by date and shift, no more than the limit. */
    List<ReportEntry> find(ReportFilter filter, int limit);
}
