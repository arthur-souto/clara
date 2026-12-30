package io.github.arthursouto.claraapi.scheduling.domain.model;

import java.util.UUID;

import io.github.arthursouto.claraapi.scheduling.domain.exceptions.InvalidInvitationCodeException;

import java.util.regex.Pattern;

public record InvitationCode(String value) {

    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    public InvitationCode {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new InvalidInvitationCodeException("Invitation code must have 1 to 64 letters, digits, '_' or '-'");
        }
    }

    public static InvitationCode random() {
        return new InvitationCode(UUID.randomUUID().toString().replace("-", ""));
    }
}
