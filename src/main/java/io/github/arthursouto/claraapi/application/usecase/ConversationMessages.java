package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.domain.model.RequestedDay;
import io.github.arthursouto.claraapi.domain.model.Reschedule;
import io.github.arthursouto.claraapi.domain.model.Appointment;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.domain.model.Shift;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

final class ConversationMessages {

    static final String OPTIONS = """
            1. Sim, estarei em casa
            2. Não estarei, quero reagendar
            3. Não quero mais a instalação""";
    static final String CANCELLATION_REASON =
            "Entendi. Pode me contar o motivo de não querer mais a instalação?";

    static final String NEW_DAY =
            "Sem problema! Em qual dia você estará em casa? Responda no formato dia/mês, por exemplo 05/01.";
    static final String INVALID_DAY = "Não entendi a data. Informe um dia a partir de hoje, nos próximos "
            + RequestedDay.MAX_DAYS_AHEAD + " dias, no formato dia/mês.";
    static String dayProblem(RequestedDay.Problem problem, LocalDate today) {
        return switch (problem) {
            case UNREADABLE -> INVALID_DAY;
            case PAST -> "Essa data já passou. Informe um dia a partir de hoje, no formato dia/mês.";
            case TOO_FAR -> "Só consigo agendar até "
                    + today.plusDays(RequestedDay.MAX_DAYS_AHEAD).format(FULL_DATE_FORMAT)
                    + ". Informe um dia até essa data.";
        };
    }

    static final String NEW_SHIFT = """
            Qual turno você prefere?

            1. Manhã
            2. Tarde""";
    static final String ASK_LOCATION = """
            Para o técnico chegar sem erro, envie sua localização (no clipe, escolha "Localização") \
            ou escreva um ponto de referência. Se preferir não informar, responda "pular".""";

    static final String ASK_LANDMARK =
            "Localização recebida. Quer deixar um ponto de referência? Escreva, ou responda \"pular\".";

    static final String PLACE_DONE = "Tudo certo. Até a visita!";

    static final String RESCHEDULE_REASON = "Pode me contar o motivo do reagendamento?";

    /** Keeps the list well below the size limit of a Telegram message. */
    private static final int LIST_LIMIT = 20;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FULL_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String ALREADY_ANSWERED = "Sua resposta para essa instalação já foi registrada.";
    private static final String CONFIRMATION = """
            Olá, %s! Aqui é da %s. Sua instalação está marcada para %s, no turno da %s. \
            Você estará em casa para receber o técnico?

            %s""";

    private ConversationMessages() {
    }

    /** What to ask about an installation, according to where its conversation stopped. */
    static String question(Installation installation, String companyName) {
        return switch (installation.step()) {
            case NOT_STARTED, AWAITING_CONFIRMATION, AWAITING_CONFIRMATION_RETRY -> CONFIRMATION.formatted(
                    installation.customerName(),
                    companyName,
                    installation.date().format(DATE_FORMAT),
                    describe(installation.shift()),
                    OPTIONS);
            case AWAITING_REASON -> CANCELLATION_REASON;
            case AWAITING_DAY, AWAITING_DAY_RETRY -> NEW_DAY;
            case AWAITING_SHIFT, AWAITING_SHIFT_RETRY -> NEW_SHIFT;
            case AWAITING_RESCHEDULE_REASON -> RESCHEDULE_REASON;
            case AWAITING_LOCATION -> ASK_LOCATION;
            case AWAITING_LANDMARK -> ASK_LANDMARK;
            case FINISHED -> ALREADY_ANSWERED;
        };
    }

    static String rescheduled(Reschedule reschedule) {
        return "Anotado: %s, no turno da %s. Vamos confirmar o novo horário com você."
                .formatted(reschedule.date().format(DATE_FORMAT), describe(reschedule.shift()));
    }

    static String allAppointments(List<Appointment> appointments) {
        return appointments.isEmpty()
                ? "Você ainda não tem agendamentos."
                : "Seus agendamentos:\n\n" + list(appointments);
    }

    static String pendingAppointments(List<Appointment> appointments) {
        List<Appointment> pending = appointments.stream().filter(Appointment::pending).toList();
        return pending.isEmpty()
                ? "Você não tem agendamentos pendentes."
                : "Pendentes de resposta:\n\n" + list(pending);
    }

    private static String list(List<Appointment> appointments) {
        String lines = appointments.stream()
                .limit(LIST_LIMIT)
                .map(ConversationMessages::line)
                .collect(Collectors.joining("\n"));
        int hidden = appointments.size() - LIST_LIMIT;
        return hidden > 0 ? lines + "\n\nE mais " + hidden + " anteriores." : lines;
    }

    private static String line(Appointment appointment) {
        Installation installation = appointment.installation();
        String line = "Nº %d, %s, %s: %s".formatted(
                appointment.number(),
                installation.date().format(DATE_FORMAT),
                describe(installation.shift()),
                describe(installation.status()));
        return appointment.pending() ? line + " → /responder_" + appointment.number() : line;
    }

    private static String describe(Shift shift) {
        return switch (shift) {
            case MORNING -> "manhã";
            case AFTERNOON -> "tarde";
        };
    }

    private static String describe(InstallationStatus status) {
        return switch (status) {
            case PENDING -> "aguardando sua resposta";
            case CONFIRMED -> "confirmado";
            case RESCHEDULE_REQUESTED -> "reagendamento solicitado";
            case CANCELLATION_REQUESTED -> "cancelamento solicitado";
            case NO_ANSWER -> "sem resposta";
            case IN_SERVICE -> "em atendimento";
        };
    }
}
