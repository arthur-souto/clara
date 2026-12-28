package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.PageResult;

public interface ReadConversationUseCase {

    PageResult<ChatMessage> messages(long appointment, PageQuery page);

    byte[] photo(long appointment, long message);

    byte[] image(long appointment);
}
