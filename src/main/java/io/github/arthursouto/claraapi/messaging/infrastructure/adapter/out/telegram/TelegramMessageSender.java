package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram;

import java.util.Optional;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram.request.SendMessageRequest;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.MessageLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

public class TelegramMessageSender implements MessageSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramMessageSender.class);

    private final RestClient restClient;

    public TelegramMessageSender(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public Optional<String> send(OutgoingMessage message) {
        SendMessageRequest request = new SendMessageRequest(message.chatId().value(), message.text().value());
        try {
            restClient.post()
                    .uri("/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
            MessageLog log = new MessageLog(request.chatId(), request.text().length());
            JsonLog.info(LOGGER, "Message sent to Telegram", "message", log);
            return Optional.empty();
        } catch (HttpClientErrorException exception) {
            if (exception.getStatusCode().isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS)) {
                throw new MessageDeliveryException(describe(exception));
            }
            throw new MessageRejectedException(describe(exception));
        } catch (RestClientResponseException exception) {
            throw new MessageDeliveryException(describe(exception));
        } catch (RestClientException exception) {
            throw new MessageDeliveryException("Telegram is unreachable");
        }
    }

    private static String describe(RestClientResponseException exception) {
        return "Telegram responded with status " + exception.getStatusCode().value();
    }
}
