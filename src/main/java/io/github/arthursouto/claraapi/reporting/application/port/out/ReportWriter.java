package io.github.arthursouto.claraapi.reporting.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;

import java.util.List;

public interface ReportWriter {

    byte[] write(List<ReportEntry> entries, ReportFilter filter);
}
