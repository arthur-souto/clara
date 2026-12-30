package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.scheduling.application.port.in.SearchAppointmentsUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.out.AppointmentSearchSource;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentSearch;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;

import java.util.EnumMap;
import java.util.Map;

public class SearchAppointmentsService implements SearchAppointmentsUseCase {

    private final AppointmentSearchSource source;

    public SearchAppointmentsService(AppointmentSearchSource source) {
        this.source = source;
    }

    @Override
    public PageResult<ReportEntry> search(AppointmentSearch search) {
        return source.search(search);
    }

    @Override
    public Map<AppointmentOutcome, Long> countByOutcome() {
        Map<AppointmentOutcome, Long> counts = new EnumMap<>(AppointmentOutcome.class);
        for (AppointmentOutcome outcome : AppointmentOutcome.values()) {
            counts.put(outcome, 0L);
        }
        counts.putAll(source.countByOutcome());
        return counts;
    }
}
