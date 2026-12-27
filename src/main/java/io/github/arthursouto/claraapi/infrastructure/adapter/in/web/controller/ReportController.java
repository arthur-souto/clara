package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.application.port.in.ExportAppointmentsUseCase;
import io.github.arthursouto.claraapi.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.infrastructure.logging.JsonLog;
import io.github.arthursouto.claraapi.infrastructure.logging.ReportLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
public class ReportController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReportController.class);
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ExportAppointmentsUseCase exportAppointments;

    public ReportController(ExportAppointmentsUseCase exportAppointments) {
        this.exportAppointments = exportAppointments;
    }

    @GetMapping("/reports/appointments.xlsx")
    public ResponseEntity<byte[]> appointments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) AppointmentOutcome outcome) {
        ReportFilter filter = new ReportFilter(from, to, outcome);
        byte[] file = exportAppointments.export(filter);
        JsonLog.info(LOGGER, "Report exported", "report", new ReportLog(
                String.valueOf(from), String.valueOf(to), String.valueOf(outcome), file.length));
        return ResponseEntity.ok()
                .contentType(XLSX)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("agendamentos.xlsx").build().toString())
                .body(file);
    }
}
