package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.scheduling.application.port.in.RegisterInstallationUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A autenticação é testada em SecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = DevInstallationController.class)
class DevInstallationControllerDisabledTest {

    private static final String BODY = """
            {"customerName": "Ana", "phone": "+5500000000000", "address": "Rua de Teste, 1",
             "date": "2026-12-29", "shift": "MORNING"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegisterInstallationUseCase registerInstallation;

    @Test
    void doesNotExistByDefault() throws Exception {
        mockMvc.perform(post("/dev/installations").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
    }
}
