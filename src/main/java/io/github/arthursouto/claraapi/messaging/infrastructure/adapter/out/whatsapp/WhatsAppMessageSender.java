package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.whatsapp;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.ChatLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.MessageLog;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Sends free text, or buttons, through the Cloud API, which is only accepted within 24 hours of the customer writing. */
public class WhatsAppMessageSender implements MessageSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(WhatsAppMessageSender.class);
    // An expired token or a rate limit is not about this message: the delivery is worth trying again.
    private static final Set<Integer> TEMPORARY = Set.of(401, 403, 429);
    // Meta's rate limits, which may arrive as a bad request: app, account, number and one customer.
    private static final Pattern RATE_LIMITED = Pattern.compile("\"code\"\\s*:\\s*(4|80007|130429|131056)\\b");

    private final RestClient restClient;
    private final String phoneNumberId;

    public WhatsAppMessageSender(RestClient restClient, String phoneNumberId) {
        this.restClient = restClient;
        this.phoneNumberId = phoneNumberId;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record Request(@JsonProperty("messaging_product") String product, String to, String type, Body text,
            WhatsAppChoices.Interactive interactive) {
    }

    private record Body(String body) {
    }

    private record Response(List<Sent> messages) {
    }

    private record Sent(String id) {
    }

    @Override
    public Optional<String> send(OutgoingMessage message) {
        String text = message.text().value();
        String to = Long.toString(message.chatId().value());
        Request request = WhatsAppChoices.of(text)
                .map(choices -> new Request("whatsapp", to, "interactive", null, choices))
                .orElseGet(() -> new Request("whatsapp", to, "text", new Body(WhatsAppChoices.plain(text)), null));
        try {
            Response response = restClient.post()
                    .uri("/{id}/messages", phoneNumberId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(Response.class);
            JsonLog.info(LOGGER, "Message sent to WhatsApp", "message",
                    new MessageLog(ChatLog.of(message.chatId()).chatId(), text.length()));
            return Optional.ofNullable(response)
                    .map(Response::messages)
                    .flatMap(sent -> sent.stream().map(Sent::id).findFirst());
        } catch (HttpClientErrorException exception) {
            if (TEMPORARY.contains(exception.getStatusCode().value())
                    || RATE_LIMITED.matcher(exception.getResponseBodyAsString()).find()) {
                throw new MessageDeliveryException(describe(exception));
            }
            throw new MessageRejectedException(describe(exception));
        } catch (RestClientResponseException exception) {
            throw new MessageDeliveryException(describe(exception));
        } catch (RestClientException exception) {
            throw new MessageDeliveryException("WhatsApp is unreachable");
        }
    }

    private static String describe(RestClientResponseException exception) {
        return "WhatsApp responded with status " + exception.getStatusCode().value();
    }
}
