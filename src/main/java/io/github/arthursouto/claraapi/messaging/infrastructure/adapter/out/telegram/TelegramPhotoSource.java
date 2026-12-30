package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram;

import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.messaging.application.port.out.PhotoSource;

/**
 * Fetches a photo from Telegram. The address of a file has the bot token in it, so failures are reported without
 * their cause, which would carry it to the logs.
 */
public class TelegramPhotoSource implements PhotoSource {

    private final RestClient api;
    private final RestClient files;

    public TelegramPhotoSource(RestClient api, RestClient files) {
        this.api = api;
        this.files = files;
    }

    private record FileResponse(File result) {
    }

    private record File(@JsonProperty("file_path") String path) {
    }

    @Override
    public byte[] fetch(String photoId) {
        try {
            FileResponse file = api.get()
                    .uri("/getFile?file_id={id}", photoId)
                    .retrieve()
                    .body(FileResponse.class);
            if (file != null && file.result() != null && file.result().path() != null) {
                byte[] image = files.get().uri("/" + file.result().path()).retrieve().body(byte[].class);
                if (image != null) {
                    return image;
                }
            }
        } catch (RestClientException exception) {
            // Reported below.
        }
        throw new ResourceNotFoundException("The photo could not be fetched");
    }
}
