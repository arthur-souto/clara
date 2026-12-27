package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.ReportEntry;

import java.time.LocalDate;
import java.util.List;

public interface ReportSource {

    List<ReportEntry> findBetween(LocalDate from, LocalDate to);
}
