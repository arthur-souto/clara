package io.github.arthursouto.claraapi.messaging.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/** The WhatsApp channel is on when the variables of the Cloud API are set, and off when none is. */
@ConfigurationProperties("whatsapp")
public record WhatsAppProperties(
        String accessToken,
        String phoneNumberId,
        String appSecret,
        String verifyToken,
        @DefaultValue("https://graph.facebook.com/v23.0") String apiUrl,
        @DefaultValue("3s") Duration connectTimeout,
        @DefaultValue("10s") Duration readTimeout) {

    public WhatsAppProperties {
        if (set(accessToken) || set(phoneNumberId) || set(appSecret) || set(verifyToken)) {
            require(accessToken, "WHATSAPP_ACCESS_TOKEN");
            require(phoneNumberId, "WHATSAPP_PHONE_NUMBER_ID");
            require(appSecret, "WHATSAPP_APP_SECRET");
            require(verifyToken, "WHATSAPP_VERIFY_TOKEN");
        }
    }

    public boolean enabled() {
        return set(accessToken);
    }

    private static boolean set(String value) {
        return value != null && !value.isBlank();
    }

    private static void require(String value, String variable) {
        if (!set(value)) {
            throw new IllegalArgumentException(variable + " must be set");
        }
    }

    @Override
    public String toString() {
        return "WhatsAppProperties[apiUrl=" + apiUrl + ", enabled=" + enabled() + "]";
    }
}
