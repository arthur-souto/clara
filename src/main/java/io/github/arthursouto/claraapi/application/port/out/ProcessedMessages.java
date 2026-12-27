package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.ChatId;

import java.util.Optional;

/** Remembers the answer to each update, because Telegram delivers it again when the answer fails to be sent. */
public interface ProcessedMessages {

    /**
     * Claims the update within the current transaction. Returns the answer already given to it, or empty when
     * this is the first delivery. A concurrent delivery of the same update waits for the first one to finish.
     */
    Optional<String> claim(ChatId chatId, long updateId);

    void remember(ChatId chatId, long updateId, String answer);
}
