package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the day a customer typed. */
public final class RequestedDay {

    /** Also keeps a date just past, typed without the year, from silently becoming next year's. */
    public static final int MAX_DAYS_AHEAD = 90;

    private static final Pattern DATE = Pattern.compile("(?:dia )?(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?");

    public enum Problem {
        UNREADABLE,
        PAST,
        TOO_FAR
    }

    private RequestedDay() {
    }

    /** Empty when the text is not a date, is in the past or is too far ahead. */
    public static Optional<LocalDate> from(MessageText text, LocalDate today) {
        return read(normalize(text), today)
                .filter(date -> !date.isBefore(today) && !date.isAfter(today.plusDays(MAX_DAYS_AHEAD)));
    }

    /** Why a text that {@link #from} rejects was not accepted. */
    public static Problem problemWith(MessageText text, LocalDate today) {
        String value = normalize(text);
        Optional<LocalDate> day = read(value, today);
        if (day.isEmpty()) {
            return Problem.UNREADABLE;
        }
        // A day typed without the year that only comes again next year is, for the customer, a day gone by.
        boolean nextYear = value.indexOf('/') == value.lastIndexOf('/') && day.get().getYear() > today.getYear();
        return day.get().isBefore(today) || nextYear ? Problem.PAST : Problem.TOO_FAR;
    }

    private static String normalize(MessageText text) {
        return text.value().strip().toLowerCase(java.util.Locale.ROOT);
    }

    private static Optional<LocalDate> read(String value, LocalDate today) {
        return switch (value) {
            case "hoje" -> Optional.of(today);
            case "amanhã", "amanha" -> Optional.of(today.plusDays(1));
            default -> parse(value, today);
        };
    }

    private static Optional<LocalDate> parse(String value, LocalDate today) {
        Matcher matcher = DATE.matcher(value);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        int day = Integer.parseInt(matcher.group(1));
        int month = Integer.parseInt(matcher.group(2));
        try {
            if (matcher.group(3) != null) {
                return Optional.of(LocalDate.of(Integer.parseInt(matcher.group(3)), month, day));
            }
            // Without the year it is the next time that day comes.
            MonthDay monthDay = MonthDay.of(month, day);
            int year = monthDay.isBefore(MonthDay.from(today)) ? today.getYear() + 1 : today.getYear();
            return Optional.of(LocalDate.of(year, month, day));
        } catch (DateTimeException exception) {
            return Optional.empty();
        }
    }
}
