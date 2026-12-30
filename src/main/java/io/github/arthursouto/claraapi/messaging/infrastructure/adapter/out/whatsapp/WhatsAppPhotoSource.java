package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.whatsapp;

import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.messaging.application.port.out.PhotoSource;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.List;

/** Fetches a media file: the Cloud API gives a temporary address, which also asks for the access token. */
public class WhatsAppPhotoSource implements PhotoSource {

    private final RestClient api;
    private final List<String> trustedHosts;

    public WhatsAppPhotoSource(RestClient api, List<String> trustedHosts) {
        this.api = api;
        this.trustedHosts = trustedHosts;
    }

    private record Media(@JsonProperty("url") String url) {
    }

    @Override
    public byte[] fetch(String photoId) {
        try {
            Media media = api.get().uri("/{id}", photoId).retrieve().body(Media.class);
            if (media != null && media.url() != null) {
                URI address = URI.create(media.url());
                // The token goes along, so it only goes to Meta.
                if (trusted(address)) {
                    byte[] image = api.get().uri(address).retrieve().body(byte[].class);
                    if (image != null) {
                        return image;
                    }
                }
            }
        } catch (RestClientException | IllegalArgumentException exception) {
            // Reported below.
        }
        throw new ResourceNotFoundException("The photo could not be fetched");
    }

    private boolean trusted(URI address) {
        String host = address.getHost();
        return "https".equals(address.getScheme()) && host != null
                && trustedHosts.stream().anyMatch(trusted -> host.equals(trusted) || host.endsWith("." + trusted));
    }
}
