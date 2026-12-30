package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.exceptions;

public class InvalidWebhookSecretException extends RuntimeException {

    public InvalidWebhookSecretException() {
        super("Invalid webhook secret");
    }
}
