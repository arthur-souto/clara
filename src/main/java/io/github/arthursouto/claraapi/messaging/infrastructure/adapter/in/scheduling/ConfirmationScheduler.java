package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.scheduling;

import io.github.arthursouto.claraapi.messaging.domain.model.ConfirmationRun;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.port.in.SendConfirmationsUseCase;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.FailureLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Off unless asked for, because it writes to real customers as soon as the application starts. */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "clara.confirmations.enabled", havingValue = "true")
public class ConfirmationScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConfirmationScheduler.class);

    private final SendConfirmationsUseCase sendConfirmations;

    public ConfirmationScheduler(SendConfirmationsUseCase sendConfirmations) {
        this.sendConfirmations = sendConfirmations;
    }

    @Scheduled(fixedDelayString = "${clara.confirmations.check-every:1m}")
    public void run() {
        try {
            ConfirmationRun result = sendConfirmations.run();
            if (!result.empty()) {
                JsonLog.info(LOGGER, "Confirmations processed", "confirmations", result);
            }
        } catch (MessageDeliveryException exception) {
            JsonLog.warn(LOGGER, "Message delivery failed", "failure", new FailureLog(exception.getMessage()));
        }
    }
}
