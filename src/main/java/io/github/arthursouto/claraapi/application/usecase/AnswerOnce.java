package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.domain.model.ChatId;

import java.util.function.Supplier;

final class AnswerOnce {

    private AnswerOnce() {
    }

    /** Must run inside a transaction, so that the answer is remembered only if the changes are kept. */
    static String answer(ProcessedMessages processed, ChatId chatId, long updateId, Supplier<String> work) {
        return processed.claim(chatId, updateId).orElseGet(() -> {
            String answer = work.get();
            processed.remember(chatId, updateId, answer);
            return answer;
        });
    }
}
