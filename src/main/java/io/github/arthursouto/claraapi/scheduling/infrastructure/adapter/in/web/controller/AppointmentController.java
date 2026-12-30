package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request.AppointmentFilterRequest;
import io.github.arthursouto.claraapi.scheduling.application.port.in.SearchAppointmentsUseCase;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentSearch;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AppointmentController {

    private final SearchAppointmentsUseCase searchAppointments;

    public AppointmentController(SearchAppointmentsUseCase searchAppointments) {
        this.searchAppointments = searchAppointments;
    }

    @GetMapping("/api/appointments")
    public ResponseEntity<PageResult<ReportEntry>> search(
            AppointmentFilterRequest filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        var search = new AppointmentSearch(filter.toFilter(), new PageQuery(page, size));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(searchAppointments.search(search));
    }

    @GetMapping("/api/appointments/summary")
    public ResponseEntity<Map<AppointmentOutcome, Long>> summary() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(searchAppointments.countByOutcome());
    }
}
