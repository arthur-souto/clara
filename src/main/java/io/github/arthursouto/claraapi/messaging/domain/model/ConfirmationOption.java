package io.github.arthursouto.claraapi.messaging.domain.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum ConfirmationOption {
    CONFIRM("1"),
    RESCHEDULE("2"),
    CANCEL("3");

    private final String answer;

    ConfirmationOption(String answer) {
        this.answer = answer;
    }

    /** A bare "no" does not say whether the customer wants another day or to cancel. */
    public static boolean isBareNo(MessageText text) {
        return words(text).matches("n[ãa]o");
    }

    private boolean matches(MessageText text) {
        String words = words(text);
        return words.equals(answer) || (this == CONFIRM && words.equals("sim"));
    }

    private static String words(MessageText text) {
        return text.value().strip().toLowerCase(Locale.ROOT).replaceFirst("[\\s!.]+$", "");
    }

    public static Optional<ConfirmationOption> from(MessageText text) {
        return Arrays.stream(values())
                .filter(option -> option.matches(text))
                .findFirst();
    }
}
