package io.github.arthursouto.claraapi.shared.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.ZoneId;

@ConfigurationProperties("clara")
public record ClaraProperties(
        @DefaultValue("Clara") String companyName,
        @DefaultValue("America/Sao_Paulo") ZoneId timeZone) {

    public ClaraProperties {
        if (companyName.isBlank()) {
            throw new IllegalArgumentException("CLARA_COMPANY_NAME must not be blank");
        }
    }
}
