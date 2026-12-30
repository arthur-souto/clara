package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.exceptions;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.controller.TelegramWebhookController;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.FailureLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = TelegramWebhookController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TelegramWebhookExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramWebhookExceptionHandler.class);

    @ExceptionHandler(InvalidWebhookSecretException.class)
    public ResponseEntity<Void> handleInvalidSecret(InvalidWebhookSecretException exception) {
        JsonLog.warn(LOGGER, "Webhook request rejected", "failure", new FailureLog(exception.getMessage()));
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @ExceptionHandler({DomainException.class, MessageRejectedException.class})
    public ResponseEntity<Void> handleDiscarded(RuntimeException exception) {
        JsonLog.warn(LOGGER, "Update discarded", "failure", new FailureLog(exception.getMessage()));
        return ResponseEntity.ok().build();
    }

    @ExceptionHandler(MessageDeliveryException.class)
    public ResponseEntity<Void> handleDeliveryFailure(MessageDeliveryException exception) {
        JsonLog.warn(LOGGER, "Message delivery failed", "failure", new FailureLog(exception.getMessage()));
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
    }
}
