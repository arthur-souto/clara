package io.github.arthursouto.claraapi.identity.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.core.io.Resource;
import java.time.Duration;

/** Sign-in settings. The private key is a PKCS#8 PEM file, such as {@code file:keys/jwt-private.pem}. */
@ConfigurationProperties("clara.auth")
public record AuthProperties(
        Resource privateKey,
        @DefaultValue("false") boolean allowTemporaryKey,
        @DefaultValue("clara-api") String issuer,
        @DefaultValue("clara") String audience,
        @DefaultValue("15m") Duration tokenLifetime,
        @DefaultValue("30d") Duration sessionLifetime,
        @DefaultValue("Administrador") String adminName,
        String adminEmail,
        String adminPassword) {

    @Override
    public String toString() {
        return "AuthProperties[issuer=" + issuer + "]";
    }
}
