package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.in.RecordDeliveryFailureUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.mapper.WhatsAppMessageMapper;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request.WhatsAppWebhookRequest;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.WhatsAppProperties;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.ChatLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.FailureLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

@RestController
public class WhatsAppWebhookController {

    private static final Logger LOGGER = LoggerFactory.getLogger(WhatsAppWebhookController.class);
    private static final String PATH = "/whatsapp/webhook";
    private static final String SIGNATURE_HEADER = "X-Hub-Signature-256";

    private final ReplyToMessageUseCase replyToMessage;
    private final RecordDeliveryFailureUseCase recordFailure;
    private final WhatsAppProperties properties;
    private final JsonMapper json = JsonMapper.builder().build();

    public WhatsAppWebhookController(ReplyToMessageUseCase replyToMessage,
            RecordDeliveryFailureUseCase recordFailure, WhatsAppProperties properties) {
        this.replyToMessage = replyToMessage;
        this.recordFailure = recordFailure;
        this.properties = properties;
    }

    /** How Meta checks the address when it is registered. */
    @GetMapping(value = PATH, produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> verify(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String token,
            @RequestParam(name = "hub.challenge", required = false) String challenge) {
        if (!properties.enabled()) {
            return ResponseEntity.notFound().build();
        }
        if (!"subscribe".equals(mode) || challenge == null || !same(properties.verifyToken(), token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(challenge);
    }

    // The body is read as bytes: the signature is of exactly what was sent.
    @PostMapping(PATH)
    public ResponseEntity<Void> receive(
            @RequestHeader(name = SIGNATURE_HEADER, required = false) String signature,
            @RequestBody byte[] body) {
        if (!properties.enabled()) {
            return ResponseEntity.notFound().build();
        }
        if (!same(signatureOf(body), signature)) {
            JsonLog.warn(LOGGER, "Webhook request rejected", "failure", new FailureLog("Invalid signature"));
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        WhatsAppWebhookRequest request;
        try {
            request = json.readValue(body, WhatsAppWebhookRequest.class);
        } catch (JacksonException exception) {
            JsonLog.warn(LOGGER, "Update discarded", "failure", new FailureLog("Unreadable body"));
            return ResponseEntity.ok().build();
        }
        boolean delivered = true;
        for (WhatsAppWebhookRequest.Value value : values(request)) {
            orEmpty(value.statuses()).forEach(this::record);
            for (WhatsAppWebhookRequest.Message message : orEmpty(value.messages())) {
                delivered &= handle(message);
            }
        }
        // Anything but success makes Meta deliver again; what was answered is not answered twice.
        return delivered ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
    }

    /** Only what is about our number: the account may have others. */
    private List<WhatsAppWebhookRequest.Value> values(WhatsAppWebhookRequest request) {
        if (request == null) {
            return List.of();
        }
        return orEmpty(request.entry()).stream()
                .flatMap(entry -> orEmpty(entry.changes()).stream())
                .map(WhatsAppWebhookRequest.Change::value)
                .filter(Objects::nonNull)
                .filter(value -> value.metadata() != null
                        && properties.phoneNumberId().equals(value.metadata().phoneNumberId()))
                .toList();
    }

    private boolean handle(WhatsAppWebhookRequest.Message message) {
        try {
            WhatsAppMessageMapper.toIncomingMessage(message).ifPresentOrElse(
                    this::reply,
                    () -> JsonLog.info(LOGGER, "Message ignored", "message", new TypeLog(message.type())));
        } catch (MessageDeliveryException exception) {
            JsonLog.warn(LOGGER, "Message delivery failed", "failure", new FailureLog(exception.getMessage()));
            return false;
        } catch (DomainException | MessageRejectedException exception) {
            JsonLog.warn(LOGGER, "Update discarded", "failure", new FailureLog(exception.getMessage()));
        }
        return true;
    }

    private void reply(IncomingMessage message) {
        JsonLog.info(LOGGER, "Replying to message", "message", ChatLog.of(message.chatId()));
        replyToMessage.reply(message);
    }

    private void record(WhatsAppWebhookRequest.Status status) {
        if (!"failed".equals(status.status()) || status.id() == null) {
            return;
        }
        Integer code = orEmpty(status.errors()).stream()
                .map(WhatsAppWebhookRequest.Error::code)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        JsonLog.warn(LOGGER, "WhatsApp did not deliver a message", "failure", new FailureLog("Error " + code));
        recordFailure.undelivered(Channel.WHATSAPP, status.id());
    }

    private String signatureOf(byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.appSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is not available", exception);
        }
    }

    private static boolean same(String expected, String received) {
        return received != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8));
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    private record TypeLog(String type) {
    }
}
