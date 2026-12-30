package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.whatsapp;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The {@code → /command} lines that Telegram turns into links are plain text on WhatsApp, where they become buttons
 * to tap. Tapping one sends the command back, as tapping the link does.
 */
final class WhatsAppChoices {

    private static final Pattern CHOICE =
            Pattern.compile("(Nº (\\d+), (\\d{2}/\\d{2}), (?:no turno da )?(manhã|tarde).*?) → (/\\w+)");
    // Limits of the Cloud API for interactive messages.
    private static final int MAX_BUTTONS = 3;
    private static final int MAX_ROWS = 10;
    private static final int MAX_BODY = 1024;

    private static final String MENU_HEADING = "Olá! O que você quer fazer?";
    private static final Reply ALL = new Reply("/agendamentos", "Ver agendamentos");
    private static final Reply PENDING = new Reply("/pendentes", "Responder pendentes");
    // The two lines of the menu, which also follow a repeated question.
    private static final String MENU_LINES = "/agendamentos para ver todos\n/pendentes para responder";
    // Sentences that send the customer to a command, and the button that stands for each one.
    private static final Map<String, Reply> HINTS = Map.of(
            " Envie /pendentes para ver a lista.", PENDING,
            " Envie /agendamentos para ver os seus.", ALL);

    // The numbered answers to the main question. A tapped button sends the number, as typing it does.
    private static final Map<String, List<Reply>> ANSWERS = Map.of(
            "\n\n1. Sim, estarei em casa\n2. Não estarei, quero reagendar\n3. Não quero mais a instalação",
            List.of(new Reply("1", "Sim, estarei"), new Reply("2", "Quero reagendar"),
                    new Reply("3", "Cancelar visita")),
            "\n\n2. Quero reagendar\n3. Não quero mais a instalação",
            List.of(new Reply("2", "Quero reagendar"), new Reply("3", "Cancelar visita")),
            "\n1. Sim\n2. Não",
            List.of(new Reply("1", "Sim"), new Reply("2", "Não")),
            "\n\n1. Manhã\n2. Tarde",
            List.of(new Reply("1", "Manhã"), new Reply("2", "Tarde")));
    private static final String KEEP_HINT = "\n\nSe preferir manter a visita como está, responda \"voltar\".";

    record Interactive(String type, Body body, Action action) {
    }

    record Body(String text) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Action(List<Button> buttons, String button, List<Section> sections) {
    }

    record Button(String type, Reply reply) {
    }

    record Section(List<Reply> rows) {
    }

    record Reply(String id, String title) {
    }

    private record Choice(String number, String label, String command) {
    }

    private WhatsAppChoices() {
    }

    /** Empty when there is nothing to choose, or the text is too long to go with buttons. */
    static Optional<Interactive> of(String text) {
        if (text.equals(MENU_HEADING + "\n\n" + MENU_LINES)) {
            return Optional.of(buttons(MENU_HEADING, List.of(ALL, PENDING)));
        }
        String question = plain(text);
        // While a confirmed visit is being changed, giving up is one more button.
        boolean keepable = question.endsWith(KEEP_HINT);
        if (keepable) {
            question = question.substring(0, question.length() - KEEP_HINT.length());
        }
        for (var answers : ANSWERS.entrySet()) {
            if (question.endsWith(answers.getKey())) {
                String body = question.substring(0, question.length() - answers.getKey().length())
                        .replace("Responda com o número de uma das opções:", "Toque em uma das opções.");
                List<Reply> replies = new ArrayList<>(answers.getValue());
                if (keepable) {
                    replies.add(new Reply("voltar", "Manter visita"));
                } else if (body.contains("responda \"pular\"")) {
                    replies.add(new Reply("pular", "Pular"));
                }
                return Optional.of(buttons(body, replies));
            }
        }
        for (var hint : HINTS.entrySet()) {
            if (text.endsWith(hint.getKey())) {
                return Optional.of(buttons(text.substring(0, text.length() - hint.getKey().length()),
                        List.of(hint.getValue())));
            }
        }
        List<Choice> choices = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            Matcher matcher = CHOICE.matcher(line);
            if (matcher.matches()) {
                lines.add(matcher.group(1));
                choices.add(new Choice(matcher.group(2), matcher.group(3) + " " + matcher.group(4), matcher.group(5)));
            } else {
                lines.add(line);
            }
        }
        boolean buttons = choices.size() <= MAX_BUTTONS;
        String body = String.join("\n", lines)
                + (buttons ? "\n\nToque em um botão para escolher." : "\n\nToque em \"Escolher visita\".");
        if (choices.isEmpty() || body.length() > MAX_BODY) {
            return Optional.empty();
        }
        List<Reply> replies = choices.stream()
                .limit(MAX_ROWS)
                .map(choice -> new Reply(choice.command(), title(choice, choices)))
                .toList();
        Action action = buttons
                ? new Action(replies.stream().map(reply -> new Button("reply", reply)).toList(), null, null)
                : new Action(null, "Escolher visita", List.of(new Section(replies)));
        return Optional.of(new Interactive(buttons ? "button" : "list", new Body(body), action));
    }

    /**
     * The text to send without buttons. The menu after a repeated question is left out: its commands cannot be tapped,
     * and buttons for them would look like the answers to the question.
     */
    static String plain(String text) {
        return text.replace("\n\n" + MENU_LINES, "");
    }

    private static Interactive buttons(String body, List<Reply> replies) {
        return new Interactive("button", new Body(body),
                new Action(replies.stream().map(reply -> new Button("reply", reply)).toList(), null, null));
    }

    // Meta refuses two options with the same title: visits on the same day and shift also show their number.
    private static String title(Choice choice, List<Choice> all) {
        boolean repeated = all.stream().filter(other -> other.label().equals(choice.label())).count() > 1;
        return repeated ? choice.label() + " nº " + choice.number() : choice.label();
    }
}
