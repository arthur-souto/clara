package io.github.arthursouto.claraapi.application.port.out;

public interface PhotoSource {

    /** The image that the channel keeps under this identifier. */
    byte[] fetch(String photoId);
}
