package io.github.arthursouto.claraapi.messaging.application.port.out;

public interface PhotoSource {

    /** The image that the channel keeps under this identifier. */
    byte[] fetch(String photoId);
}
