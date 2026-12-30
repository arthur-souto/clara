package io.github.arthursouto.claraapi.messaging.application.port.in;

import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;

public interface StartConversationUseCase {

    void start(String messageId, InvitationCode code, ChatId chatId);

    /** Tells the chat that the invitation it opened cannot be used there. */
    void refuse(ChatId chatId);
}
