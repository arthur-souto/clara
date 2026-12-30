package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.reporting.application.port.in.ExportAppointmentsUseCase;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A autenticação é testada em SecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(
        controllers = ReportController.class,
        properties = {"telegram.bot-token=t", "telegram.webhook-secret=s"})
@EnableConfigurationProperties(TelegramProperties.class)
class ReportControllerTest {

    private static final String PATH = "/reports/appointments.xlsx";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExportAppointmentsUseCase exportAppointments;

    @Test
    void downloadsTheFilteredReport() throws Exception {
        when(exportAppointments.export(any())).thenReturn(new byte[] {1});

        mockMvc.perform(get(PATH)
                        .param("from", "2026-12-26").param("outcome", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"agendamentos.xlsx\""));

        verify(exportAppointments).export(
                new ReportFilter(LocalDate.of(2026, 12, 26), null, AppointmentOutcome.CONFIRMED));
    }

    @Test
    void rejectsAnUnknownFilter() throws Exception {
        mockMvc.perform(get(PATH).param("outcome", "X"))
                .andExpect(status().isBadRequest());
    }
}
