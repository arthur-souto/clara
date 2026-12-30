package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.channel;

import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.messaging.application.port.out.PhotoSource;

/**
 * Asks each photo to the channel that keeps it. A WhatsApp identifier is stored with a prefix, which Telegram
 * identifiers never have.
 */
public class ChannelPhotoSource implements PhotoSource {

    public static final String WHATSAPP_PREFIX = "wa:";

    private final PhotoSource telegram;
    private final PhotoSource whatsApp;

    public ChannelPhotoSource(PhotoSource telegram, PhotoSource whatsApp) {
        this.telegram = telegram;
        this.whatsApp = whatsApp;
    }

    @Override
    public byte[] fetch(String photoId) {
        if (!photoId.startsWith(WHATSAPP_PREFIX)) {
            return telegram.fetch(photoId);
        }
        if (whatsApp == null) {
            throw new ResourceNotFoundException("The photo could not be fetched");
        }
        return whatsApp.fetch(photoId.substring(WHATSAPP_PREFIX.length()));
    }
}
