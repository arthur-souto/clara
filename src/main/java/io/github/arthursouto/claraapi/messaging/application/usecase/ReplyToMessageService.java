package io.github.arthursouto.claraapi.messaging.application.usecase;

import java.util.Optional;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.time.Instant;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.scheduling.domain.model.Appointment;
import io.github.arthursouto.claraapi.scheduling.domain.model.Check;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.scheduling.domain.model.RequestedDay;
import io.github.arthursouto.claraapi.scheduling.domain.model.RequestedShift;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import io.github.arthursouto.claraapi.messaging.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.messaging.domain.model.ConfirmationOption;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;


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
    private static final Pattern CHANGE_COMMAND =
            Pattern.compile("/?(cancelar|remarcar|reagendar)(?:_(\\d{1,18}))?[\\s!.]*");
    private static final Pattern KEEP_COMMAND = Pattern.compile("/?voltar[\\s!.]*");
    private static final String NO_CONFIRMED_VISIT =
            "Não encontrei uma visita confirmada para mudar. Envie /agendamentos para ver os seus.";
    private static final String UNKNOWN_PHONE = """
            Olá! Aqui é da %s. Não encontrei uma instalação para este número. \
            Se você está esperando uma visita, fale com a empresa.""";
    private static final String CONFIRMED = "Perfeito, visita confirmada!";
    private static final Set<String> NO = Set.of("não", "nao");
    private static final int LANDMARK_LIMIT = 200;
    private static final int ADDRESS_LIMIT = 255;
    private static final String CANCELLED = "Obrigado por avisar. Registramos o seu pedido de cancelamento.";
    private static final String FORWARDED = "Não consegui entender. Um atendente vai continuar a conversa.";
    private static final String NOTED_FOR_ATTENDANT =
            "Anotado. Um atendente vai continuar a conversa com você.";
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
    private final SessionRecorder recorder;
    private final CustomerRecognition recognition;

    public ReplyToMessageService(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            String companyName,
            Clock clock,
            SessionRecorder recorder,
            CustomerRecognition recognition) {
        this.recognition = recognition;
        this.clock = clock;
        this.recorder = recorder;
        this.processed = processed;
        this.companyName = companyName;
        this.installations = installations;
        this.transaction = transaction;
        this.messageSender = messageSender;
    }

    @Override
    public void reply(IncomingMessage message) {
        Instant received = recorder.now();
        // Filled when the message belongs to a scheduling session. A redelivered one fills nothing.
        AtomicReference<InvitationCode> session = new AtomicReference<>();
        Optional<String> answer = transaction.execute(() -> AnswerOnce.answer(
                processed, message.chatId(), message.messageId(), () -> {
                    if (!recognition.recognizes(message.chatId())) {
                        return UNKNOWN_PHONE.formatted(companyName);
                    }
                    String text = answerTo(message, session);
                    if (session.get() != null) {
                        recorder.received(session.get(), message.chatId().channel(), message, received);
                    }
                    return text;
                }));
        if (answer.isEmpty()) {
            return;
        }
        if (session.get() != null && message.photoId() != null) {
            recorder.copyPhoto(message.photoId());
        }
        // Nothing to say: a person is talking to this customer.
        if (answer.get().isEmpty()) {
            return;
        }
        try {
            deliver(message.chatId(), answer.get(), session.get());
        } catch (MessageDeliveryException exception) {
            processed.failed(message.chatId(), message.messageId());
            throw exception;
        }
    }

    private void deliver(ChatId chatId, String answer, InvitationCode session) {
        boolean delivered = false;
        Optional<String> sentAs = Optional.empty();
        try {
            sentAs = messageSender.send(new OutgoingMessage(chatId, new MessageText(answer)));
            delivered = true;
        } finally {
            if (session != null) {
                recorder.sent(session, chatId.channel(), answer, delivered, sentAs);
            }
        }
    }

    private String answerTo(IncomingMessage message, AtomicReference<InvitationCode> session) {
        if (message.location() != null) {
            return locate(message.chatId(), message.location(), session);
        }
        if (message.photoId() != null) {
            return receivePhoto(message.chatId(), message.photoId(), session);
        }
        String command = message.text().value().strip().toLowerCase(Locale.ROOT);
        if (ALL_COMMANDS.contains(command)) {
            return ConversationMessages.allAppointments(installations.findAllByChat(message.chatId()));
        }
        if (command.equals(PENDING_COMMAND)) {
            return ConversationMessages.pendingAppointments(installations.findAllByChat(message.chatId()));
        }
        if (KEEP_COMMAND.matcher(command).matches()) {
            Optional<Installation> changing = installations.findActiveByChat(message.chatId())
                    .filter(Installation::changingVisit);
            if (changing.isPresent()) {
                return keep(of(changing.get(), session));
            }
        }
        Matcher change = CHANGE_COMMAND.matcher(command);
        if (change.matches()) {
            Optional<String> answer = change(message.chatId(), change.group(1), change.group(2), session);
            if (answer.isPresent()) {
                return answer.get();
            }
        }
        Matcher chosen = ANSWER_COMMAND.matcher(command);
        if (chosen.matches()) {
            return select(message.chatId(), Long.parseLong(chosen.group(1)), session);
        }
        Optional<Installation> active = installations.findActiveByChat(message.chatId());
        if (active.isEmpty()) {
            Optional<Installation> waiting = waiting(message.chatId());
            if (waiting.isPresent()) {
                return note(waiting.get(), session);
            }
        }
        // On WhatsApp nobody opens a link: writing is what starts the question about the next visit.
        if (message.chatId().channel() == Channel.WHATSAPP && active.map(this::isOver).orElse(true)) {
            Optional<Long> pending = installations.nextPendingVisit(message.chatId(), LocalDate.now(clock));
            if (pending.isPresent()) {
                return select(message.chatId(), pending.get(), session);
            }
        }
        return active
                .map(installation -> of(installation, session))
                .map(installation -> GREETING.matcher(command).matches()
                        ? remind(installation)
                        : advance(installation, message.text()))
                .orElse(MENU);
    }

    private boolean isOver(Installation installation) {
        return installation.date().isBefore(LocalDate.now(clock));
    }

    /**
     * "cancelar" or "remarcar": about the confirmation being asked, or else about a confirmed visit still to come.
     * Empty when there is nothing to change and the open conversation should read the text as usual.
     */
    private Optional<String> change(
            ChatId chatId, String command, String number, AtomicReference<InvitationCode> session) {
        boolean cancel = command.equals("cancelar");
        LocalDate today = LocalDate.now(clock);
        Optional<Installation> active = installations.findActiveByChat(chatId);
        if (number == null && active.isPresent()) {
            Installation open = active.get();
            if (open.step() == ConversationStep.AWAITING_CONFIRMATION
                    || open.step() == ConversationStep.AWAITING_CONFIRMATION_RETRY) {
                return Optional.of(choose(of(open, session),
                        cancel ? ConfirmationOption.CANCEL : ConfirmationOption.RESCHEDULE));
            }
            if (open.status() == InstallationStatus.CONFIRMED && !open.date().isBefore(today)) {
                return Optional.of(reopen(of(open, session), cancel));
            }
        }
        List<Long> ahead = installations.confirmedVisitsAhead(chatId, today);
        if (number != null || ahead.size() == 1) {
            long wanted = number == null ? ahead.getFirst() : Long.parseLong(number);
            return Optional.of(Optional.of(wanted)
                    .filter(ahead::contains)
                    .flatMap(found -> installations.findByNumber(chatId, found))
                    .map(installation -> reopen(of(installation, session), cancel))
                    .orElse(NO_CONFIRMED_VISIT));
        }
        if (!ahead.isEmpty()) {
            List<Appointment> visits = installations.findAllByChat(chatId).stream()
                    .filter(appointment -> ahead.contains(appointment.number()))
                    .toList();
            return Optional.of(ConversationMessages.chooseVisit(visits, cancel ? "cancelar" : "remarcar"));
        }
        return active.isPresent() || waiting(chatId).isPresent() ? Optional.empty() : Optional.of(NO_CONFIRMED_VISIT);
    }

    private String reopen(Installation installation, boolean cancel) {
        // What was still to be said about the place stays unsaid, even if the visit is kept afterwards.
        if (installation.awaitingChecklist() || installation.awaitingPlace()
                || installation.step() == ConversationStep.AWAITING_ADDRESS
                || installation.step() == ConversationStep.AWAITING_NEW_ADDRESS) {
            installations.save(installation, Movement.CHECKLIST_SKIPPED);
        }
        Installation next = cancel
                ? installation.askToCancelConfirmed()
                : installation.askToRescheduleConfirmed();
        installations.save(next, cancel ? Movement.REASON_REQUESTED : Movement.RESCHEDULE_REQUESTED);
        return "Visita de " + ConversationMessages.visit(next) + ".\n\n"
                + ConversationMessages.question(next, companyName, installations);
    }

    private String keep(Installation installation) {
        installations.save(installation.keepVisit(), Movement.VISIT_KEPT);
        return "Certo, a visita continua confirmada para " + ConversationMessages.visit(installation) + ".";
    }

    /** A location sent out of turn changes nothing: the pending question is asked again. */
    private String locate(ChatId chatId, Location location, AtomicReference<InvitationCode> session) {
        return installations.findActiveByChat(chatId)
                .map(installation -> of(installation, session))
                .map(installation -> {
                    if (!installation.awaitingPlace()) {
                        return remind(installation);
                    }
                    installations.saveLocation(installation.code(), location);
                    installations.save(installation.askLandmark(), Movement.LOCATION_RECEIVED);
                    return ConversationMessages.ASK_LANDMARK;
                })
                .orElseGet(() -> noteForAttendant(chatId, session));
    }

    private String receivePhoto(ChatId chatId, String photoId, AtomicReference<InvitationCode> session) {
        return installations.findActiveByChat(chatId)
                .map(installation -> of(installation, session))
                .map(installation -> {
                    if (installation.step() != ConversationStep.AWAITING_PHOTO) {
                        return remind(installation);
                    }
                    installations.savePhoto(installation.code(), photoId);
                    installations.save(installation.finishChecklist(), Movement.PHOTO_RECEIVED);
                    return ConversationMessages.PLACE_DONE;
                })
                .orElseGet(() -> noteForAttendant(chatId, session));
    }

    /** A visit still to come whose conversation a person has to continue. */
    private Optional<Installation> waiting(ChatId chatId) {
        LocalDate today = LocalDate.now(clock);
        return installations.findAllByChat(chatId).stream()
                .map(Appointment::installation)
                .filter(installation -> installation.status() == InstallationStatus.IN_SERVICE
                        && (!installation.date().isBefore(today)
                                || installations.attendantReplied(installation.code())))
                .findFirst();
    }

    private String noteForAttendant(ChatId chatId, AtomicReference<InvitationCode> session) {
        return waiting(chatId)
                .map(installation -> note(installation, session))
                .orElse(MENU);
    }

    private String note(Installation installation, AtomicReference<InvitationCode> session) {
        of(installation, session);
        return installations.attendantReplied(installation.code()) ? "" : NOTED_FOR_ATTENDANT;
    }

    private String describePlace(Installation installation, MessageText text) {
        if (skips(text) || NO.contains(normalized(text))) {
            installations.save(installation.askChecklist(), Movement.LOCATION_SKIPPED);
        } else if (isOptionNumber(text)) {
            return ConversationMessages.question(installation, companyName, installations);
        } else {
            String answer = text.value().strip();
            installations.saveLandmark(installation.code(),
                    answer.substring(0, Math.min(answer.length(), LANDMARK_LIMIT)));
            installations.save(installation.askChecklist(), Movement.LANDMARK_RECEIVED);
        }
        return ConversationMessages.ASK_ADULT;
    }

    /** Yes or no to one question about the place; anything else asks it again. */
    private String check(Installation installation, Check check, MessageText text) {
        if (skips(text)) {
            return skipChecklist(installation);
        }
        String answer = normalized(text);
        boolean yes = answer.equals("1") || answer.equals("sim");
        if (!yes && !answer.equals("2") && !NO.contains(answer)) {
            return ConversationMessages.question(installation, companyName, installations);
        }
        installations.saveCheck(installation.code(), check, yes);
        Installation next = installation.nextQuestion();
        installations.save(next, Movement.CHECK_ANSWERED);
        return ConversationMessages.question(next, companyName, installations);
    }

    private String awaitPhoto(Installation installation, MessageText text) {
        return skips(text) ? skipChecklist(installation) : ConversationMessages.ASK_PHOTO;
    }

    private String skipChecklist(Installation installation) {
        installations.save(installation.finishChecklist(), Movement.CHECKLIST_SKIPPED);
        return ConversationMessages.PLACE_DONE;
    }

    private static String normalized(MessageText text) {
        return text.value().strip().toLowerCase(Locale.ROOT).replaceAll("[.!]+$", "");
    }

    private static boolean skips(MessageText text) {
        return normalized(text).equals("pular");
    }

    /** Says which session the message being answered belongs to. */
    private static Installation of(Installation installation, AtomicReference<InvitationCode> session) {
        session.set(installation.code());
        return installation;
    }

    // A greeting is not an answer: it changes nothing and does not count as "not understood".
    private String remind(Installation installation) {
        return ConversationMessages.question(installation, companyName, installations) + "\n\n" + COMMANDS;
    }

    private String select(ChatId chatId, long number, AtomicReference<InvitationCode> session) {
        return installations.findByNumber(chatId, number)
                .map(installation -> of(installation, session))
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
        return ConversationMessages.question(asked, companyName, installations);
    }

    private String advance(Installation installation, MessageText text) {
        if (chosenDayHasPassed(installation)) {
            installations.save(installation.askNewDayAgain(), Movement.RESCHEDULE_REQUESTED);
            return "A data escolhida já passou. " + ConversationMessages.NEW_DAY;
        }
        return switch (installation.step()) {
            case AWAITING_ADDRESS -> confirmAddress(installation, text);
            case AWAITING_NEW_ADDRESS -> newAddress(installation, text);
            case AWAITING_LOCATION, AWAITING_LANDMARK -> describePlace(installation, text);
            case AWAITING_ADULT -> check(installation, Check.ADULT_PRESENT, text);
            case AWAITING_POWER -> check(installation, Check.POWER_OUTLET, text);
            case AWAITING_ACCESS -> check(installation, Check.ACCESS, text);
            case AWAITING_PHOTO -> awaitPhoto(installation, text);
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
                Installation next = installations.addressOf(installation.code()).isPresent()
                        ? confirmed.askAddress()
                        : afterAddress(confirmed);
                installations.save(next, Movement.CONFIRMED);
                installations.recordAnswer(installation.code(), CustomerAnswer.confirmed());
                yield CONFIRMED + "\n\n" + ConversationMessages.question(next, companyName, installations);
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

    /** The location is asked for only when it is not known yet. */
    private Installation afterAddress(Installation installation) {
        return installations.knowsPlace(installation.code())
                ? installation.askChecklist()
                : installation.askLocation();
    }

    private String confirmAddress(Installation installation, MessageText text) {
        String answer = normalized(text);
        if (answer.equals("1") || answer.equals("sim")) {
            installations.saveAddressAnswer(installation.code(), true);
            Installation next = afterAddress(installation);
            installations.save(next, Movement.ADDRESS_CONFIRMED);
            return ConversationMessages.question(next, companyName, installations);
        }
        if (answer.equals("2") || NO.contains(answer)) {
            // The location kept for this customer points at the address that is wrong.
            installations.saveAddressAnswer(installation.code(), false);
            installations.save(installation.askNewAddress(), Movement.ADDRESS_REJECTED);
            return ConversationMessages.ASK_NEW_ADDRESS;
        }
        return ConversationMessages.question(installation, companyName, installations);
    }

    /** Kept beside the registered address until somebody checks it. */
    private String newAddress(Installation installation, MessageText text) {
        String answer = text.value().strip();
        if (isOptionNumber(text) || NO.contains(normalized(text)) || normalized(text).equals("sim")) {
            return ConversationMessages.ASK_NEW_ADDRESS;
        }
        if (!skips(text)) {
            installations.saveNewAddress(installation.code(),
                    answer.substring(0, Math.min(answer.length(), ADDRESS_LIMIT)));
        }
        installations.save(installation.askLocation(), Movement.ADDRESS_INFORMED);
        return ConversationMessages.ADDRESS_NOTED + "\n\n" + ConversationMessages.ASK_LOCATION;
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
        return ConversationMessages.question(installation, companyName, installations);
    }
}
