package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.application.port.in.ListAppointmentsUseCase;
import io.github.arthursouto.claraapi.domain.model.Activity;
import io.github.arthursouto.claraapi.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.domain.model.ReportFilter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Read endpoints behind the front end. They expose customer data and must be authenticated before production. */
@RestController
@RequestMapping("/api")
public class DashboardController {

    private final ListAppointmentsUseCase listAppointments;

    private final ListActivitiesUseCase listActivities;

    public DashboardController(ListAppointmentsUseCase listAppointments, ListActivitiesUseCase listActivities) {
        this.listAppointments = listAppointments;
        this.listActivities = listActivities;
    }

    @GetMapping("/appointments")
    public ResponseEntity<List<ReportEntry>> appointments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) AppointmentOutcome outcome) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(listAppointments.list(new ReportFilter(from, to, outcome)));
    }

    @GetMapping("/activities")
    public ResponseEntity<List<Activity>> activities(@RequestParam(defaultValue = "15") int limit) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(listActivities.recent(limit));
    }
}
