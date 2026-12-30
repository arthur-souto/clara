package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** One size of a photo; Telegram sends several, the largest last. */
public record TelegramPhotoDto(@JsonProperty("file_id") String fileId) {
}
