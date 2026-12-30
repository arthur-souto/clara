package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.in.StartConversationUseCase;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.exceptions.InvalidWebhookSecretException;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.mapper.TelegramUpdateMapper;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request.TelegramUpdateRequest;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.ChatLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.MessageLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.RefusalLog;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.UpdateLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
public class TelegramWebhookController {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramWebhookController.class);
    private static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    private final ReplyToMessageUseCase replyToMessage;
    private final StartConversationUseCase startConversation;
    private final byte[] webhookSecret;

    public TelegramWebhookController(
            ReplyToMessageUseCase replyToMessage,
            StartConversationUseCase startConversation,
            TelegramProperties properties) {
        this.replyToMessage = replyToMessage;
        this.startConversation = startConversation;
        this.webhookSecret = properties.webhookSecret().getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/telegram/webhook")
    public void receive(
            @RequestHeader(name = SECRET_HEADER, required = false) String secret,
            @RequestBody TelegramUpdateRequest update
    ) {
        verify(secret);
        JsonLog.info(LOGGER, "Update received", "update", new UpdateLog(update.updateId()));
        TelegramUpdateMapper.toIncomingMessage(update).ifPresentOrElse(
                this::handle,
                () -> JsonLog.info(LOGGER, "Update ignored", "update", new UpdateLog(update.updateId())));
    }

    private void handle(IncomingMessage message) {
        TelegramUpdateMapper.toInvitationCode(message).ifPresentOrElse(
                code -> start(message.messageId(), code, message.chatId()),
                () -> reply(message));
    }

    private void start(String messageId, InvitationCode code, ChatId chatId) {
        JsonLog.info(LOGGER, "Starting conversation", "message", ChatLog.of(chatId));
        try {
            startConversation.start(messageId, code, chatId);
        } catch (ConflictException exception) {
            JsonLog.warn(LOGGER, "Invitation refused", "failure",
                    new RefusalLog(chatId.value(), exception.getMessage()));
            startConversation.refuse(chatId);
        }
    }

    private void reply(IncomingMessage message) {
        MessageLog log = new MessageLog(ChatLog.of(message.chatId()).chatId(), message.text().value().length());
        JsonLog.info(LOGGER, "Replying to message", "message", log);
        replyToMessage.reply(message);
    }

    private void verify(String secret) {
        if (secret == null || !MessageDigest.isEqual(webhookSecret, secret.getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidWebhookSecretException();
        }
    }
}
