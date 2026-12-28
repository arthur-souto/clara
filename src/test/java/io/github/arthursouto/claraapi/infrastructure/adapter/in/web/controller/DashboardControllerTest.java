package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.application.port.in.ListAppointmentsUseCase;
import io.github.arthursouto.claraapi.domain.model.Activity;
import io.github.arthursouto.claraapi.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.domain.model.Movement;
import io.github.arthursouto.claraapi.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.infrastructure.config.TelegramProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A autenticação é testada em SecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(
        controllers = DashboardController.class,
        properties = {"telegram.bot-token=t", "telegram.webhook-secret=s"})
@EnableConfigurationProperties(TelegramProperties.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ListAppointmentsUseCase listAppointments;

    @MockitoBean
    private ListActivitiesUseCase listActivities;

    @Test
    void listsTheFilteredAppointmentsWithoutCaching() throws Exception {
        mockMvc.perform(get("/api/appointments").param("outcome", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));

        verify(listAppointments).list(new ReportFilter(null, null, AppointmentOutcome.PENDING));
    }

    @Test
    void listsTheRecentActivities() throws Exception {
        when(listActivities.recent(15)).thenReturn(List.of(
                new Activity(7, "Ana", Movement.CONFIRMED, Instant.parse("2026-12-27T12:00:00Z"))));

        mockMvc.perform(get("/api/activities"))
                .andExpect(jsonPath("$[0].movement").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].at").value("2026-12-27T12:00:00Z"));
    }
}
