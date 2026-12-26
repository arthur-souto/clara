package io.github.arthursouto.claraapi.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("clara")
public record ClaraProperties(@DefaultValue("Clara") String companyName) {

    public ClaraProperties {
        if (companyName.isBlank()) {
            throw new IllegalArgumentException("CLARA_COMPANY_NAME must not be blank");
        }
    }
}
