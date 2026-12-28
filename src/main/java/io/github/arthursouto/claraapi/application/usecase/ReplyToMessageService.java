package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.domain.model.Location;
import io.github.arthursouto.claraapi.domain.model.RequestedDay;
import io.github.arthursouto.claraapi.domain.model.RequestedShift;
import io.github.arthursouto.claraapi.domain.model.Shift;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import io.github.arthursouto.claraapi.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.domain.model.ConfirmationOption;
import io.github.arthursouto.claraapi.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.domain.model.Movement;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;


public class ReplyToMessageService implements ReplyToMessageUseCase {

    private static final String COMMANDS = """
            /agendamentos para ver todos
            /pendentes para responder""";
    private static final String MENU = "Olá! O que você quer fazer?\n\n" + COMMANDS;
    private static final Pattern GREETING = Pattern.compile(
            "(oi+e*s?|ol[áa]|opa|e a[íi]|bom dia|boa tarde|boa noite|ajuda|/ajuda)[\\s!.,?]*");
    private static final String NOT_FOUND = "Não encontrei esse agendamento. Envie /pendentes para ver a lista.";
    private static final Set<String> ALL_COMMANDS = Set.of("/agendamentos", "/start", "start", "menu");
    private static final String PENDING_COMMAND = "/pendentes";
    private static final Pattern ANSWER_COMMAND = Pattern.compile("/responder_(\\d{1,18})");
    private static final String CONFIRMED = "Perfeito! Estamos nos deslocando.";
    private static final Set<String> SKIP = Set.of("pular", "não", "nao");
    private static final int LANDMARK_LIMIT = 200;
    private static final String CANCELLED = "Obrigado por avisar. Registramos o seu pedido de cancelamento.";
    private static final String FORWARDED = "Não consegui entender. Um atendente vai continuar a conversa.";
    private static final String PAST_DAY_FORWARDED =
            "Essa data já passou. Um atendente vai continuar a conversa.";
    private static final String REPEAT =
            "Não entendi. Responda com o número de uma das opções:\n\n" + ConversationMessages.OPTIONS;

    private static final String RESCHEDULE_OR_CANCEL = """
            Entendi. Você quer outro dia ou não quer mais a instalação?

            2. Quero reagendar
            3. Não quero mais a instalação""";

    private final InstallationRepository installations;
    private final TransactionRunner transaction;
    private final MessageSender messageSender;
    private final ProcessedMessages processed;
    private final String companyName;
    private final Clock clock;

    public ReplyToMessageService(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            String companyName,
            Clock clock) {
        this.clock = clock;
        this.processed = processed;
        this.companyName = companyName;
        this.installations = installations;
        this.transaction = transaction;
        this.messageSender = messageSender;
    }

    @Override
    public void reply(IncomingMessage message) {
        String answer = transaction.execute(() -> AnswerOnce.answer(
                processed, message.chatId(), message.updateId(), () -> answerTo(message)));
        messageSender.send(new OutgoingMessage(message.chatId(), new MessageText(answer)));
    }

    private String answerTo(IncomingMessage message) {
        if (message.location() != null) {
            return locate(message.chatId(), message.location());
        }
        String command = message.text().value().strip().toLowerCase(Locale.ROOT);
        if (ALL_COMMANDS.contains(command)) {
            return ConversationMessages.allAppointments(installations.findAllByChat(message.chatId()));
        }
        if (command.equals(PENDING_COMMAND)) {
            return ConversationMessages.pendingAppointments(installations.findAllByChat(message.chatId()));
        }
        Matcher chosen = ANSWER_COMMAND.matcher(command);
        if (chosen.matches()) {
            return select(message.chatId(), Long.parseLong(chosen.group(1)));
        }
        return installations.findActiveByChat(message.chatId())
                .map(installation -> GREETING.matcher(command).matches()
                        ? remind(installation)
                        : advance(installation, message.text()))
                .orElse(MENU);
    }

    /** A location sent out of turn changes nothing: the pending question is asked again. */
    private String locate(ChatId chatId, Location location) {
        return installations.findActiveByChat(chatId)
                .map(installation -> {
                    if (!installation.awaitingPlace()) {
                        return remind(installation);
                    }
                    installations.saveLocation(installation.code(), location);
                    installations.save(installation.askLandmark(), Movement.LOCATION_RECEIVED);
                    return ConversationMessages.ASK_LANDMARK;
                })
                .orElse(MENU);
    }

    private String describePlace(Installation installation, MessageText text) {
        String answer = text.value().strip();
        if (SKIP.contains(answer.toLowerCase(Locale.ROOT).replaceAll("[.!]+$", ""))) {
            installations.save(installation.finishPlace(), Movement.LOCATION_SKIPPED);
        } else if (isOptionNumber(text)) {
            return ConversationMessages.question(installation, companyName);
        } else {
            installations.saveLandmark(installation.code(),
                    answer.substring(0, Math.min(answer.length(), LANDMARK_LIMIT)));
            installations.save(installation.finishPlace(), Movement.LANDMARK_RECEIVED);
        }
        return ConversationMessages.PLACE_DONE;
    }

    // A greeting is not an answer: it changes nothing and does not count as "not understood".
    private String remind(Installation installation) {
        return ConversationMessages.question(installation, companyName) + "\n\n" + COMMANDS;
    }

    private String select(ChatId chatId, long number) {
        return installations.findByNumber(chatId, number)
                .map(this::askAbout)
                .orElse(NOT_FOUND);
    }

    // Saving makes it the installation that the next "1", "2" or "3" refers to.
    private String askAbout(Installation installation) {
        Installation asked = installation.step() == ConversationStep.NOT_STARTED
                ? installation.askConfirmation()
                : installation;
        if (asked.status() == InstallationStatus.PENDING || asked.status() == InstallationStatus.NO_ANSWER) {
            installations.save(asked, Movement.SELECTED);
        }
        return ConversationMessages.question(asked, companyName);
    }

    private String advance(Installation installation, MessageText text) {
        if (chosenDayHasPassed(installation)) {
            installations.save(installation.askNewDayAgain(), Movement.RESCHEDULE_REQUESTED);
            return "A data escolhida já passou. " + ConversationMessages.NEW_DAY;
        }
        return switch (installation.step()) {
            case AWAITING_LOCATION, AWAITING_LANDMARK -> describePlace(installation, text);
            case AWAITING_REASON -> isOptionNumber(text)
                    ? repeatReasonQuestion(installation)
                    : cancel(installation, text);
            case AWAITING_DAY, AWAITING_DAY_RETRY -> RequestedDay.from(text, LocalDate.now(clock))
                    .map(day -> chooseDay(installation, day))
                    .orElseGet(() -> rejectDay(installation, text));
            case AWAITING_SHIFT, AWAITING_SHIFT_RETRY -> RequestedShift.from(text)
                    .map(shift -> chooseShift(installation, shift))
                    .orElseGet(() -> repeatOrForward(installation, ConversationMessages.NEW_SHIFT));
            case AWAITING_RESCHEDULE_REASON -> isOptionNumber(text)
                    ? repeatReasonQuestion(installation)
                    : reschedule(installation, text);
            default -> ConfirmationOption.from(text)
                    .map(option -> choose(installation, option))
                    .orElseGet(() -> repeatOrForward(
                            installation, ConfirmationOption.isBareNo(text) ? RESCHEDULE_OR_CANCEL : REPEAT));
        };
    }

    private boolean chosenDayHasPassed(Installation installation) {
        return installation.step() != ConversationStep.FINISHED
                && installation.reschedule() != null
                && installation.reschedule().date().isBefore(LocalDate.now(clock));
    }

    // An option number is not a reason.
    private static boolean isOptionNumber(MessageText text) {
        return text.value().strip().matches("[123]");
    }

    private String choose(Installation installation, ConfirmationOption option) {
        return switch (option) {
            case CONFIRM -> {
                Installation confirmed = installation.confirm();
                boolean known = installations.knowsPlace(installation.code());
                installations.save(known ? confirmed : confirmed.askLocation(), Movement.CONFIRMED);
                installations.recordAnswer(installation.code(), CustomerAnswer.confirmed());
                yield known ? CONFIRMED : CONFIRMED + "\n\n" + ConversationMessages.ASK_LOCATION;
            }
            case RESCHEDULE -> {
                installations.save(installation.askNewDay(), Movement.RESCHEDULE_REQUESTED);
                yield ConversationMessages.NEW_DAY;
            }
            case CANCEL -> {
                installations.save(installation.askCancellationReason(), Movement.REASON_REQUESTED);
                yield ConversationMessages.CANCELLATION_REASON;
            }
        };
    }

    private String chooseDay(Installation installation, LocalDate day) {
        installations.save(installation.chooseDay(day), Movement.DAY_CHOSEN);
        return ConversationMessages.NEW_SHIFT;
    }

    private String rejectDay(Installation installation, MessageText text) {
        LocalDate today = LocalDate.now(clock);
        RequestedDay.Problem problem = RequestedDay.problemWith(text, today);
        String answer = repeatOrForward(installation, ConversationMessages.dayProblem(problem, today));
        // The attendant message says "I did not understand", which is not true of a date that was read.
        return problem == RequestedDay.Problem.PAST && answer.equals(FORWARDED) ? PAST_DAY_FORWARDED : answer;
    }

    private String chooseShift(Installation installation, Shift shift) {
        installations.save(installation.chooseShift(shift), Movement.SHIFT_CHOSEN);
        return ConversationMessages.RESCHEDULE_REASON;
    }

    private String reschedule(Installation installation, MessageText reason) {
        installations.save(installation.requestReschedule(), Movement.RESCHEDULED);
        installations.recordAnswer(
                installation.code(), CustomerAnswer.rescheduled(installation.reschedule(), reason));
        InvitationCode code = new InvitationCode(UUID.randomUUID().toString().replace("-", ""));
        installations.scheduleAgain(installation.code(), code, installation.reschedule());
        return ConversationMessages.rescheduled(installation.reschedule());
    }

    private String cancel(Installation installation, MessageText reason) {
        installations.save(installation.cancel(), Movement.CANCELLED);
        installations.recordAnswer(installation.code(), CustomerAnswer.cancelled(reason));
        return CANCELLED;
    }

    private String repeatOrForward(Installation installation, String question) {
        Installation next = installation.misunderstood();
        boolean forwarded = next.status() == InstallationStatus.IN_SERVICE;
        installations.save(next, forwarded ? Movement.FORWARDED_TO_ATTENDANT : Movement.NOT_UNDERSTOOD);
        return forwarded ? FORWARDED : question;
    }

    private String repeatReasonQuestion(Installation installation) {
        installations.save(installation, Movement.REASON_REPEATED);
        return ConversationMessages.question(installation, companyName);
    }
}
