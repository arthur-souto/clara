package io.github.arthursouto.claraapi.messaging.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.time.LocalTime;

@ConfigurationProperties("clara.confirmations")
public record ConfirmationProperties(
        @DefaultValue("30m") Duration reminderAfter,
        @DefaultValue("30m") Duration noAnswerAfter,
        @DefaultValue("08:00") LocalTime from,
        @DefaultValue("20:00") LocalTime until) {

    public ConfirmationProperties {
        if (!from.isBefore(until)) {
            throw new IllegalArgumentException("clara.confirmations.from must be before until");
        }
    }
}
