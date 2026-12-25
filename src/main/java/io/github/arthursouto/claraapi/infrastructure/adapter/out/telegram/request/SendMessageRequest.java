package io.github.arthursouto.claraapi.infrastructure.adapter.out.telegram.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SendMessageRequest(@JsonProperty("chat_id") long chatId, String text) {
}
