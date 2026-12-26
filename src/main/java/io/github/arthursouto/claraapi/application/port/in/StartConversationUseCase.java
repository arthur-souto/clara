package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;

public interface StartConversationUseCase {

    void start(InvitationCode code, ChatId chatId);
}
