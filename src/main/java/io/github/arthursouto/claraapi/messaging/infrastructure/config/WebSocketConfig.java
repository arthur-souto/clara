package io.github.arthursouto.claraapi.messaging.infrastructure.config;

import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.socket.PanelEvents;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final JwtDecoder decoder;

    public WebSocketConfig(JwtDecoder decoder) {
        this.decoder = decoder;
    }

    @Bean
    PanelEvents panelEvents() {
        return new PanelEvents(decoder);
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Any origin: there is no cookie to abuse, and nothing is sent before a valid token arrives.
        registry.addHandler(panelEvents(), "/ws/events").setAllowedOriginPatterns("*");
    }
}
