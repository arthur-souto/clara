package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.customers.domain.model.Contact;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.scheduling.domain.model.Check;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.scheduling.domain.model.Reschedule;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import io.github.arthursouto.claraapi.scheduling.domain.model.Appointment;
import io.github.arthursouto.claraapi.messaging.application.port.out.CustomerContacts;
import io.github.arthursouto.claraapi.messaging.application.port.out.ProcessedMessages;
import java.util.Set;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

class ReplyToMessageServiceTest {

    private static final ChatId CHAT = new ChatId(5);
    private static final String REASON_QUESTION =
            "Entendi. Pode me contar o motivo de não querer mais a instalação?";

    private Installation stored = new Installation(
            new InvitationCode("abc"), "Ana", LocalDate.of(2026, 12, 29), Shift.MORNING, CHAT,
            InstallationStatus.PENDING, ConversationStep.AWAITING_CONFIRMATION);
    private final List<CustomerAnswer> answers = new ArrayList<>();
    private boolean knownPlace = true;
    private List<Long> ahead = List.of(7L);
    private Optional<Long> pendingVisit = Optional.empty();
    private boolean open = true;
    private String address;
    private final List<String> newAddresses = new ArrayList<>();
    private final List<Location> locations = new ArrayList<>();
    private final List<String> landmarks = new ArrayList<>();
    private final Map<Check, Boolean> checks = new HashMap<>();
    private final List<String> photos = new ArrayList<>();
    private final List<String> kept = new ArrayList<>();
    private final List<Reschedule> scheduledAgain = new ArrayList<>();
    private final List<String> sent = new ArrayList<>();
    private final List<Movement> movements = new ArrayList<>();
    private final InstallationRepository repository = new InstallationRepository() {
        @Override
        public Optional<Installation> findByCode(InvitationCode code) {
            return Optional.of(stored);
        }

        @Override
        public Optional<Installation> findActiveByChat(ChatId chatId) {
            return Optional.of(stored)
                    .filter(installation -> open && installation.chatId().equals(chatId))
                    .filter(installation -> installation.step() != ConversationStep.FINISHED);
        }

        @Override
        public void save(Installation installation, Movement movement) {
            stored = installation;
            movements.add(movement);
        }

        @Override
        public List<Appointment> findAllByChat(ChatId chatId) {
            return Optional.of(stored).filter(i -> i.chatId().equals(chatId))
                    .map(i -> new Appointment(7, i)).stream().toList();
        }

        @Override
        public Optional<Installation> findByNumber(ChatId chatId, long number) {
            return number == 7 && stored.chatId().equals(chatId) ? Optional.of(stored) : Optional.empty();
        }

        @Override
        public List<Long> confirmedVisitsAhead(ChatId chatId, LocalDate today) {
            return stored.status() == InstallationStatus.CONFIRMED && !stored.date().isBefore(today)
                    ? ahead
                    : List.of();
        }

        @Override
        public Optional<Long> nextPendingVisit(ChatId chatId, LocalDate today) {
            return pendingVisit;
        }

        @Override
        public boolean knowsPlace(InvitationCode code) {
            return knownPlace;
        }

        @Override
        public Optional<String> addressOf(InvitationCode code) {
            return Optional.ofNullable(address);
        }

        @Override
        public void saveAddressAnswer(InvitationCode code, boolean right) {
            if (!right) {
                knownPlace = false;
            }
        }

        @Override
        public void saveNewAddress(InvitationCode code, String informed) {
            newAddresses.add(informed);
        }

        @Override
        public void saveLocation(InvitationCode code, Location location) {
            locations.add(location);
        }

        @Override
        public void saveLandmark(InvitationCode code, String landmark) {
            landmarks.add(landmark);
        }

        @Override
        public void saveCheck(InvitationCode code, Check check, boolean answer) {
            checks.put(check, answer);
        }

        @Override
        public void savePhoto(InvitationCode code, String photoId) {
            photos.add(photoId);
        }

        @Override
        public void scheduleAgain(InvitationCode original, InvitationCode code, Reschedule when) {
            assertThat(code).isNotEqualTo(original);
            scheduledAgain.add(when);
        }

        @Override
        public void recordAnswer(InvitationCode code, CustomerAnswer answer) {
            answers.add(answer);
        }
    };
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final Map<String, String> answered = new HashMap<>();
    private final Set<String> unsent = new HashSet<>();
    private final ProcessedMessages processed = new ProcessedMessages() {
        @Override
        public Optional<String> claim(ChatId chatId, String messageId) {
            String key = chatId.value() + ":" + messageId;
            if (!answered.containsKey(key)) {
                return Optional.empty();
            }
            return Optional.of(unsent.remove(key) ? answered.get(key) : "");
        }

        @Override
        public void remember(ChatId chatId, String messageId, String answer) {
            answered.put(chatId.value() + ":" + messageId, answer);
        }

        @Override
        public void failed(ChatId chatId, String messageId) {
            unsent.add(chatId.value() + ":" + messageId);
        }
    };
    private long updates;
    private final List<Contact> registered = new ArrayList<>();
    private final Map<ChatId, Long> linked = new HashMap<>();
    private final CustomerContacts contacts = new CustomerContacts() {
        @Override
        public boolean isLinked(ChatId chatId) {
            return linked.containsKey(chatId);
        }

        @Override
        public List<Contact> withPhoneEnding(String digits) {
            return registered.stream()
                    .filter(contact -> contact.phone().replaceAll("\\D", "").endsWith(digits))
                    .toList();
        }

        @Override
        public void link(long customer, ChatId chatId) {
            linked.put(chatId, customer);
        }
    };
    private final ReplyToMessageService service = new ReplyToMessageService(
            repository, transaction, message -> {
                sent.add(message.text().value());
                return Optional.empty();
            }, processed, "Acme",
            Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC),
            Recorders.into(kept), new CustomerRecognition(contacts));

    @Test
    void confirms() {
        say(" 1 ");

        assertThat(stored.status()).isEqualTo(InstallationStatus.CONFIRMED);
        assertThat(answers).containsExactly(CustomerAnswer.confirmed());
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst()).startsWith("Perfeito, visita confirmada!").contains("adulto");
        assertThat(movements).containsExactly(Movement.CONFIRMED);
    }

    @Test
    void asksWhereTheCustomerIsAfterConfirmingAndKeepsBothAnswers() {
        knownPlace = false;

        say("1");
        service.reply(new IncomingMessage(
                nextId(), CHAT, new MessageText("(localização)"), new Location(-29.7, -51.1)));
        say("Portão azul ao lado da padaria");

        assertThat(sent.getFirst()).startsWith("Perfeito, visita confirmada!").contains("localização");
        assertThat(locations).containsExactly(new Location(-29.7, -51.1));
        assertThat(landmarks).containsExactly("Portão azul ao lado da padaria");
        assertThat(stored.status()).isEqualTo(InstallationStatus.CONFIRMED);
        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_ADULT);
        assertThat(movements).containsExactly(
                Movement.CONFIRMED, Movement.LOCATION_RECEIVED, Movement.LANDMARK_RECEIVED);
    }

    @Test
    void letsTheCustomerSkipTheLocation() {
        knownPlace = false;

        say("1");
        say("1");
        say("Pular.");

        assertThat(landmarks).isEmpty();
        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_ADULT);
    }

    @Test
    void asksAboutThePlaceAndReceivesThePhoto() {
        say("1");
        say("sim");
        say("talvez");
        say("2");
        say("Não");
        say("segue");
        service.reply(new IncomingMessage(nextId(), CHAT, new MessageText("(foto)"), null, "file-1"));

        assertThat(checks).containsExactlyInAnyOrderEntriesOf(
                Map.of(Check.ADULT_PRESENT, true, Check.POWER_OUTLET, false, Check.ACCESS, false));
        assertThat(photos).containsExactly("file-1");
        assertThat(stored.status()).isEqualTo(InstallationStatus.CONFIRMED);
        assertThat(stored.step()).isEqualTo(ConversationStep.FINISHED);
        assertThat(sent.getLast()).startsWith("Tudo certo. Até a visita!");
    }

    @Test
    void letsTheCustomerSkipTheQuestionsAboutThePlace() {
        say("1");
        say("pular");

        assertThat(checks).isEmpty();
        assertThat(stored.step()).isEqualTo(ConversationStep.FINISHED);
    }

    @Test
    void asksTheQuestionAgainWhenALocationArrivesOutOfTurn() {
        service.reply(new IncomingMessage(
                nextId(), CHAT, new MessageText("(localização)"), new Location(1, 1)));

        assertThat(locations).isEmpty();
        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_CONFIRMATION);
        assertThat(movements).isEmpty();
    }

    @Test
    void keepsTheMessagesOfTheSessionAndLeavesTheListsOut() {
        say("/agendamentos");
        say("3");
        say("Mudei de ideia");

        assertThat(kept).containsExactly(
                "< 3", "> " + REASON_QUESTION,
                "< Mudei de ideia", "> Obrigado por avisar. Registramos o seu pedido de cancelamento.");
    }

    @Test
    void asksWhetherTheAddressIsRightAndGoesOnWhenItIs() {
        address = "Rua A, 1";

        say("1");
        assertThat(sent.getLast()).contains("Rua A, 1", "O endereço está certo?");
        say("talvez");
        assertThat(sent.getLast()).contains("Rua A, 1");
        say("1");

        assertThat(sent.getLast()).contains("Haverá um adulto no local?");
    }

    @Test
    void takesTheRightAddressWhenTheRegisteredOneIsWrong() {
        address = "Rua A, 1";

        say("1");
        say("2");
        say("sim");
        assertThat(newAddresses).isEmpty();
        say("Rua B, 2, Centro");

        assertThat(newAddresses).containsExactly("Rua B, 2, Centro");
        assertThat(sent.getLast()).contains("Um atendente vai conferir", "envie sua localização");
    }

    @Test
    void cancelsWithTheReason() {
        say("3");
        say("Contratei outra empresa");

        assertThat(stored.status()).isEqualTo(InstallationStatus.CANCELLATION_REQUESTED);
        assertThat(answers).extracting(CustomerAnswer::reason).containsExactly("Contratei outra empresa");
        assertThat(sent).containsExactly(
                REASON_QUESTION, "Obrigado por avisar. Registramos o seu pedido de cancelamento.");
        assertThat(movements).containsExactly(Movement.REASON_REQUESTED, Movement.CANCELLED);
    }

    @Test
    void doesNotTakeAnOptionNumberAsTheReason() {
        say("3");
        say("3");

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_REASON);
        assertThat(answers).isEmpty();
        assertThat(sent).containsExactly(REASON_QUESTION, REASON_QUESTION);
        assertThat(movements).containsExactly(Movement.REASON_REQUESTED, Movement.REASON_REPEATED);
    }

    @Test
    void reschedulesWithDayShiftAndReason() {
        say("2");
        say("05/01");
        say("Tarde");
        say("Vou viajar");

        assertThat(stored.status()).isEqualTo(InstallationStatus.RESCHEDULE_REQUESTED);
        assertThat(answers).containsExactly(CustomerAnswer.rescheduled(
                new Reschedule(LocalDate.of(2027, 1, 5), Shift.AFTERNOON), new MessageText("Vou viajar")));
        assertThat(scheduledAgain).containsExactly(new Reschedule(LocalDate.of(2027, 1, 5), Shift.AFTERNOON));
        assertThat(movements).containsExactly(
                Movement.RESCHEDULE_REQUESTED, Movement.DAY_CHOSEN, Movement.SHIFT_CHOSEN, Movement.RESCHEDULED);
        assertThat(sent.getLast()).startsWith("Anotado: 05/01, no turno da tarde.");
    }

    @Test
    void asksForTheDayAgainWhenItPassedBeforeTheReason() {
        stored = stored.askNewDay().chooseDay(LocalDate.of(2026, 12, 26)).chooseShift(Shift.MORNING);

        say("viagem");

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_DAY);
        assertThat(answers).isEmpty();
        assertThat(sent.getLast()).startsWith("A data escolhida já passou.");
    }

    @Test
    void asksForTheDayOnceMoreAndThenForwards() {
        say("2");
        say("26/12");

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_DAY_RETRY);
        assertThat(sent.getLast()).startsWith("Essa data já passou.");

        say("quinta");

        assertThat(stored.status()).isEqualTo(InstallationStatus.IN_SERVICE);
        assertThat(answers).isEmpty();
    }

    @Test
    void keepsTheQuestionOfTheRescheduleStepOnAGreeting() {
        say("2");
        say("amanhã");
        say("oi");

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_SHIFT);
        assertThat(sent.getLast()).contains("1. Manhã");
    }

    @Test
    void repeatsTheOptionsOnceAndThenForwards() {
        say("talvez");
        say("não sei");

        assertThat(stored.status()).isEqualTo(InstallationStatus.IN_SERVICE);
        assertThat(sent).hasSize(2);
        assertThat(sent.getFirst()).contains("1. Sim, estarei em casa");
        assertThat(sent.getLast()).contains("atendente");
        assertThat(movements).containsExactly(Movement.NOT_UNDERSTOOD, Movement.FORWARDED_TO_ATTENDANT);
    }

    @Test
    void saysWhenNothingIsPending() {
        say("1");
        say("pular");
        say("qualquer coisa");

        assertThat(answers).containsExactly(CustomerAnswer.confirmed());
        assertThat(sent.getLast()).startsWith("Olá! O que você quer fazer?");
    }

    @Test
    void answersARepeatedMessageOnlyOnce() {
        IncomingMessage unclear = new IncomingMessage("99", CHAT, new MessageText("talvez"));

        service.reply(unclear);
        service.reply(unclear);

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_CONFIRMATION_RETRY);
        assertThat(movements).containsExactly(Movement.NOT_UNDERSTOOD);
        assertThat(sent).hasSize(1);
    }

    @Test
    void listsTheAppointmentsWithoutTakingTheCommandAsTheReason() {
        say("3");
        say("/agendamentos");

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_REASON);
        assertThat(sent.getLast()).contains("Nº 7, 29/12, manhã: aguardando sua resposta → /responder_7");
    }

    @Test
    void asksAboutTheChosenAppointment() {
        say("/responder_7");

        assertThat(movements).containsExactly(Movement.SELECTED);
        assertThat(sent.getLast()).contains("Aqui é da Acme", "29/12");
    }

    @Test
    void doesNotReopenAnAnsweredAppointment() {
        say("1");
        say("pular");
        say("/responder_7");
        say("/pendentes");

        assertThat(movements).containsExactly(Movement.CONFIRMED, Movement.CHECKLIST_SKIPPED);
        assertThat(sent).endsWith(
                "Sua resposta para essa instalação já foi registrada.", "Você não tem agendamentos pendentes.");
    }

    @Test
    void doesNotFindAnUnknownNumber() {
        say("/responder_999");

        assertThat(movements).isEmpty();
        assertThat(sent.getLast()).startsWith("Não encontrei esse agendamento.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"oi", "Ois", "Oiee!", "Olá", "bom dia", "/ajuda"})
    void remindsTheQuestionOnAGreetingWithoutCountingIt(String greeting) {
        say(greeting);
        say(greeting);

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_CONFIRMATION);
        assertThat(movements).isEmpty();
        assertThat(sent.getLast()).contains("1. Sim, estarei em casa", "/agendamentos");
    }

    @Test
    void doesNotTakeAGreetingAsTheReason() {
        say("3");
        say("oi");

        assertThat(stored.step()).isEqualTo(ConversationStep.AWAITING_REASON);
        assertThat(answers).isEmpty();
    }

    @Test
    void cancelsAConfirmedVisitAfterAskingTheReason() {
        say("1");
        say("pular");
        say("pular");

        say("Cancelar");
        assertThat(stored.status()).isEqualTo(InstallationStatus.CONFIRMED);
        assertThat(stored.changingVisit()).isTrue();
        assertThat(sent.getLast()).contains("29/12", REASON_QUESTION, "voltar");

        say("vou viajar");
        assertThat(stored.status()).isEqualTo(InstallationStatus.CANCELLATION_REQUESTED);
        assertThat(answers.getLast().reason()).isEqualTo("vou viajar");
    }

    @Test
    void movesAConfirmedVisitInTheMiddleOfTheChecklist() {
        say("1");

        say("remarcar");
        say("05/01");
        say("2");
        say("imprevisto");

        assertThat(stored.status()).isEqualTo(InstallationStatus.RESCHEDULE_REQUESTED);
        assertThat(scheduledAgain).containsExactly(new Reschedule(LocalDate.of(2027, 1, 5), Shift.AFTERNOON));
        assertThat(movements).contains(Movement.CHECKLIST_SKIPPED, Movement.RESCHEDULE_REQUESTED);
    }

    @Test
    void keepsTheVisitWhenTheCustomerGivesUpOnTheChange() {
        say("1");
        say("cancelar");

        say("voltar");

        assertThat(stored.status()).isEqualTo(InstallationStatus.CONFIRMED);
        assertThat(stored.step()).isEqualTo(ConversationStep.FINISHED);
        assertThat(movements.getLast()).isEqualTo(Movement.VISIT_KEPT);
    }

    @Test
    void asksWhichVisitWhenThereIsMoreThanOne() {
        say("1");
        say("pular");
        say("pular");
        ahead = List.of(7L, 8L);

        say("cancelar");
        assertThat(sent.getLast()).contains("/cancelar_7").doesNotContain("/cancelar_8 ");
        assertThat(stored.changingVisit()).isFalse();

        say("/cancelar_7");
        assertThat(stored.changingVisit()).isTrue();
    }

    @Test
    void cancelBeforeAnsweringIsTheSameAsTheThirdOption() {
        say("cancelar");

        assertThat(sent.getLast()).isEqualTo(REASON_QUESTION);
        assertThat(stored.status()).isEqualTo(InstallationStatus.PENDING);
    }

    @Test
    void thereIsNothingToChangeAfterTheDay() {
        say("1");
        say("pular");
        say("pular");
        ahead = List.of();

        say("cancelar");

        assertThat(stored.status()).isEqualTo(InstallationStatus.CONFIRMED);
        assertThat(sent.getLast()).startsWith("Não encontrei uma visita confirmada");
    }

    @Test
    void keepsWhatIsWrittenWhileWaitingForAnAttendant() {
        say("talvez");
        say("sei lá");
        assertThat(stored.status()).isEqualTo(InstallationStatus.IN_SERVICE);

        say("alguém pode me ligar?");
        say("cancelar");

        assertThat(sent.getLast()).isEqualTo("Anotado. Um atendente vai continuar a conversa com você.");
        assertThat(stored.status()).isEqualTo(InstallationStatus.IN_SERVICE);
    }

    private static final ChatId WHATSAPP = new ChatId(Channel.WHATSAPP, 555188887777L);

    @Test
    void recognizesTheCustomerByPhoneWithoutTheNinthDigit() {
        registered.add(new Contact(1, "(51) 98888-7777"));

        service.reply(new IncomingMessage("wamid.a", WHATSAPP, new MessageText("oi")));

        assertThat(linked).containsEntry(WHATSAPP, 1L);
        assertThat(sent).singleElement().asString().doesNotContain("Não encontrei uma instalação");
    }

    @Test
    void tellsNothingToAPhoneThatIsNotRegisteredOrBelongsToTwoCustomers() {
        service.reply(new IncomingMessage("wamid.a", WHATSAPP, new MessageText("1")));
        registered.add(new Contact(1, "51 98888-7777"));
        registered.add(new Contact(2, "+55 51 8888-7777"));
        service.reply(new IncomingMessage("wamid.b", WHATSAPP, new MessageText("1")));

        assertThat(linked).isEmpty();
        assertThat(movements).isEmpty();
        assertThat(sent).hasSize(2).allMatch(text -> text.contains("Não encontrei uma instalação"));
    }

    @Test
    void asksAboutThePendingVisitInsteadOfReadingTheFirstMessageAsAnAnswer() {
        linked.put(WHATSAPP, 1L);
        pendingVisit = Optional.of(7L);
        stored = new Installation(stored.code(), "Ana", stored.date(), stored.shift(), WHATSAPP,
                InstallationStatus.PENDING, ConversationStep.NOT_STARTED);
        open = false;

        service.reply(new IncomingMessage("wamid.a", WHATSAPP, new MessageText("1")));

        assertThat(movements).containsExactly(Movement.SELECTED);
        assertThat(stored.status()).isEqualTo(InstallationStatus.PENDING);
        assertThat(sent).singleElement().asString().contains("Você estará em casa");
    }

    private void say(String text) {
        service.reply(new IncomingMessage(nextId(), CHAT, new MessageText(text)));
    }

    private String nextId() {
        return String.valueOf(++updates);
    }
}
