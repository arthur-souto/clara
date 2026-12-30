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
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verifyNoInteractions;

// A autenticação é testada em SecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(
        controllers = DevInstallationController.class,
        properties = {
                "clara.dev-endpoints.enabled=true",
                "telegram.bot-token=test-token",
                "telegram.webhook-secret=test-secret",
                "telegram.bot-username="})
@EnableConfigurationProperties(TelegramProperties.class)
class DevInstallationControllerWithoutBotUsernameTest {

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
    void doesNotRegisterWhenTheUrlCannotBeBuilt() throws Exception {
        mockMvc.perform(post("/dev/installations?asUrl=true").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnprocessableContent());

        verifyNoInteractions(registerInstallation);
    }
}
