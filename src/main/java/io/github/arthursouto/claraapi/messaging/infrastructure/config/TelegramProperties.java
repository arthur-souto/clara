package io.github.arthursouto.claraapi.messaging.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("telegram")
public record TelegramProperties(
        String botToken,
        String webhookSecret,
        String botUsername,
        @DefaultValue("https://api.telegram.org") String apiUrl,
        @DefaultValue("3s") Duration connectTimeout,
        @DefaultValue("10s") Duration readTimeout) {

    public TelegramProperties {
        require(botToken, "TELEGRAM_BOT_TOKEN");
        require(webhookSecret, "TELEGRAM_WEBHOOK_SECRET");
    }

    private static void require(String value, String variable) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(variable + " must be set");
        }
    }

    @Override
    public String toString() {
        return "TelegramProperties[apiUrl=" + apiUrl + "]";
    }
}
