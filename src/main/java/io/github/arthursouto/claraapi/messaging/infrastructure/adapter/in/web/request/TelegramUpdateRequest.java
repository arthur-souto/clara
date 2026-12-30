package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.dto.TelegramMessageDto;

public record TelegramUpdateRequest(@JsonProperty("update_id") Long updateId, TelegramMessageDto message) {
}
