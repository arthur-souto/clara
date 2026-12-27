package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.domain.model.ReportFilter;

import java.util.List;

public interface ReportWriter {

    byte[] write(List<ReportEntry> entries, ReportFilter filter);
}
