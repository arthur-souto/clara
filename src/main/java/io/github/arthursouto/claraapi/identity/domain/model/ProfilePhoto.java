package io.github.arthursouto.claraapi.identity.domain.model;

import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;

/** A small picture of the user. The type comes from the content, never from what the caller says. */
public record ProfilePhoto(String contentType, byte[] content) {

    public static final int MAX_BYTES = 1024 * 1024;

    public static ProfilePhoto of(byte[] content) {
        if (content.length > MAX_BYTES) {
            throw new BusinessRuleException("The photo must have at most 1 MB");
        }
        if (matches(content, 0, 0x89, 'P', 'N', 'G')) {
            return new ProfilePhoto("image/png", content);
        }
        if (matches(content, 0, 0xFF, 0xD8, 0xFF)) {
            return new ProfilePhoto("image/jpeg", content);
        }
        if (matches(content, 0, 'R', 'I', 'F', 'F') && matches(content, 8, 'W', 'E', 'B', 'P')) {
            return new ProfilePhoto("image/webp", content);
        }
        throw new BusinessRuleException("The photo must be a PNG, JPEG or WebP image");
    }

    private static boolean matches(byte[] content, int from, int... expected) {
        if (content.length < from + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((content[from + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
