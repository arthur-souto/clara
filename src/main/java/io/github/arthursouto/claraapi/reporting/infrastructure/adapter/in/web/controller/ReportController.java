package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request.AppointmentFilterRequest;
import io.github.arthursouto.claraapi.reporting.application.port.in.ExportAppointmentsUseCase;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import io.github.arthursouto.claraapi.reporting.infrastructure.logging.ReportLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;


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
    public ResponseEntity<byte[]> appointments(AppointmentFilterRequest request) {
        ReportFilter filter = request.toFilter();
        byte[] file = exportAppointments.export(filter);
        JsonLog.info(LOGGER, "Report exported", "report", new ReportLog(
                String.valueOf(filter.from()), String.valueOf(filter.to()), String.valueOf(filter.outcomes()), file.length));
        return ResponseEntity.ok()
                .contentType(XLSX)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("agendamentos.xlsx").build().toString())
                .body(file);
    }
}
