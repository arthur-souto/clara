package io.github.arthursouto.claraapi.shared.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

// A autenticação é testada em SecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(
        controllers = FeaturesController.class,
        properties = {"telegram.bot-token=t", "telegram.webhook-secret=s", "clara.dev-endpoints.enabled=true"})
@EnableConfigurationProperties(TelegramProperties.class)
class FeaturesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void reportsTheDevScreensAsAvailable() throws Exception {
        mockMvc.perform(get("/api/features"))
                .andExpect(content().json("{\"devEndpoints\":true}"));
    }
}
