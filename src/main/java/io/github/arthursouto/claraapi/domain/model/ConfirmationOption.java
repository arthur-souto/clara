package io.github.arthursouto.claraapi.domain.model;

import java.util.Arrays;
import java.util.Optional;

public enum ConfirmationOption {
    CONFIRM("1"),
    RESCHEDULE("2"),
    CANCEL("3");

    private final String answer;

    ConfirmationOption(String answer) {
        this.answer = answer;
    }

    public static Optional<ConfirmationOption> from(MessageText text) {
        return Arrays.stream(values())
                .filter(option -> option.answer.equals(text.value().strip()))
                .findFirst();
    }
}
