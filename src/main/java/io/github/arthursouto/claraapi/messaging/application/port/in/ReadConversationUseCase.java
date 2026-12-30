package io.github.arthursouto.claraapi.messaging.application.port.in;

import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;

public interface ReadConversationUseCase {

    PageResult<ChatMessage> messages(long appointment, PageQuery page);

    byte[] photo(long appointment, long message);

    byte[] image(long appointment);
}
