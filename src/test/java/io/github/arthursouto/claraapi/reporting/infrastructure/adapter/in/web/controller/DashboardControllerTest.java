package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.reporting.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.reporting.domain.model.Activity;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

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
    private ListActivitiesUseCase listActivities;

    @Test
    void listsAPageOfTheRecentActivities() throws Exception {
        var page = new PageQuery(0, 15);
        when(listActivities.recent(page)).thenReturn(PageResult.of(List.of(
                new Activity(7, "Ana", Movement.CONFIRMED, Instant.parse("2026-12-27T12:00:00Z"))), 1, page));

        mockMvc.perform(get("/api/activities"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].movement").value("CONFIRMED"))
                .andExpect(jsonPath("$.items[0].at").value("2026-12-27T12:00:00Z"));
    }
}
