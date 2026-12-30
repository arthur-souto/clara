package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.scheduling.application.port.in.RegisterInstallationUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

// A autenticação é testada em SecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(
        controllers = DevInstallationController.class,
        properties = {
                "clara.dev-endpoints.enabled=true",
                "telegram.bot-token=test-token",
                "telegram.webhook-secret=test-secret",
                "telegram.bot-username=test_bot"})
@EnableConfigurationProperties(TelegramProperties.class)
class DevInstallationControllerTest {

    private static final String BODY = """
            {"customerName": "Ana", "phone": "+5500000000000", "address": "Rua de Teste, 1",
             "date": "2026-12-29", "shift": "MORNING"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean

    private io.github.arthursouto.claraapi.messaging.application.port.in.FindInvitationUseCase findInvitation;


    @MockitoBean
    private RegisterInstallationUseCase registerInstallation;

    @Test
    void returnsTheInvitationCode() throws Exception {
        when(registerInstallation.register(any())).thenReturn(new InvitationCode("abc"));

        mockMvc.perform(post("/dev/installations").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("abc"))
                .andExpect(jsonPath("$.url").doesNotExist());

        verify(registerInstallation).register(new NewInstallation(
                "Ana", "+5500000000000", "Rua de Teste, 1", LocalDate.of(2026, 12, 29), Shift.MORNING));
    }

    @Test
    void returnsTheInvitationUrl() throws Exception {
        when(registerInstallation.register(any())).thenReturn(new InvitationCode("abc"));

        mockMvc.perform(post("/dev/installations?asUrl=true").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("https://t.me/test_bot?start=abc"))
                .andExpect(jsonPath("$.code").doesNotExist());
    }

    @Test
    void rejectsMissingFields() throws Exception {
        mockMvc.perform(post("/dev/installations").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registerInstallation);
    }

    @Test
    void returnsTheInvitationLinkAgain() throws Exception {
        org.mockito.Mockito.when(findInvitation.find(7))
                .thenReturn(new io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode("abc"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/dev/installations/7/invite"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.url").value(org.hamcrest.Matchers.endsWith("?start=abc")));
    }
}
