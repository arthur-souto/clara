package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.exceptions;

public class InvalidWebhookSecretException extends RuntimeException {

    public InvalidWebhookSecretException() {
        super("Invalid webhook secret");
    }
}
