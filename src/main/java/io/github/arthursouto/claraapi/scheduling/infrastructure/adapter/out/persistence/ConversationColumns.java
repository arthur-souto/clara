package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;

import java.util.Arrays;

/** Translates the domain enums to the Portuguese values stored in the database. */
public final class ConversationColumns {

    private ConversationColumns() {
    }

    public static String of(InstallationStatus status) {
        return switch (status) {
            case PENDING -> "PENDENTE";
            case CONFIRMED -> "CONFIRMADA";
            case RESCHEDULE_REQUESTED -> "REAGENDAMENTO_SOLICITADO";
            case CANCELLATION_REQUESTED -> "CANCELAMENTO_SOLICITADO";
            case NO_ANSWER -> "SEM_RESPOSTA";
            case IN_SERVICE -> "EM_ATENDIMENTO";
        };
    }

    public static String of(ConversationStep step) {
        return switch (step) {
            case NOT_STARTED -> "NAO_INICIADA";
            case AWAITING_CONFIRMATION -> "AGUARDANDO_CONFIRMACAO";
            case AWAITING_CONFIRMATION_RETRY -> "AGUARDANDO_NOVA_CONFIRMACAO";
            case AWAITING_DAY -> "AGUARDANDO_DIA";
            case AWAITING_DAY_RETRY -> "AGUARDANDO_DIA_NOVAMENTE";
            case AWAITING_SHIFT -> "AGUARDANDO_TURNO";
            case AWAITING_SHIFT_RETRY -> "AGUARDANDO_TURNO_NOVAMENTE";
            case AWAITING_RESCHEDULE_REASON -> "AGUARDANDO_MOTIVO_REAGENDAR";
            case AWAITING_REASON -> "AGUARDANDO_MOTIVO";
            case AWAITING_ADDRESS -> "AGUARDANDO_ENDERECO";
            case AWAITING_NEW_ADDRESS -> "AGUARDANDO_NOVO_ENDERECO";
            case AWAITING_LOCATION -> "AGUARDANDO_LOCALIZACAO";
            case AWAITING_LANDMARK -> "AGUARDANDO_REFERENCIA";
            case AWAITING_ADULT -> "AGUARDANDO_ADULTO";
            case AWAITING_POWER -> "AGUARDANDO_ENERGIA";
            case AWAITING_ACCESS -> "AGUARDANDO_ACESSO";
            case AWAITING_PHOTO -> "AGUARDANDO_FOTO";
            case FINISHED -> "FINALIZADA";
        };
    }

    public static String of(CustomerAnswer.Type type) {
        return switch (type) {
            case CONFIRMED -> "CONFIRMOU";
            case RESCHEDULED -> "REAGENDOU";
            case CANCELLED -> "CANCELOU";
        };
    }

    public static String of(Movement movement) {
        return switch (movement) {
            case REGISTERED -> "CADASTRO";
            case CONVERSATION_STARTED -> "CONVERSA_INICIADA";
            case LINK_REOPENED -> "LINK_REABERTO";
            case SELECTED -> "AGENDAMENTO_SELECIONADO";
            case CONFIRMED -> "CONFIRMACAO";
            case RESCHEDULE_REQUESTED -> "PEDIDO_REAGENDAMENTO";
            case DAY_CHOSEN -> "DIA_INFORMADO";
            case SHIFT_CHOSEN -> "TURNO_INFORMADO";
            case RESCHEDULED -> "REAGENDAMENTO_CONCLUIDO";
            case REASON_REQUESTED -> "MOTIVO_SOLICITADO";
            case REASON_REPEATED -> "MOTIVO_REPETIDO";
            case CANCELLED -> "CANCELAMENTO";
            case NOT_UNDERSTOOD -> "NAO_ENTENDIDO";
            case FORWARDED_TO_ATTENDANT -> "ENCAMINHADO_ATENDENTE";
            case CONFIRMATION_SENT -> "CONFIRMACAO_ENVIADA";
            case REMINDER_SENT -> "LEMBRETE_ENVIADO";
            case NO_ANSWER_MARKED -> "SEM_RESPOSTA";
            case LOCATION_RECEIVED -> "LOCALIZACAO_RECEBIDA";
            case LANDMARK_RECEIVED -> "REFERENCIA_RECEBIDA";
            case LOCATION_SKIPPED -> "LOCALIZACAO_DISPENSADA";
            case CHECK_ANSWERED -> "CHECKLIST_RESPONDIDO";
            case CHECKLIST_SKIPPED -> "CHECKLIST_DISPENSADO";
            case PHOTO_RECEIVED -> "FOTO_RECEBIDA";
            case ADDRESS_CONFIRMED -> "ENDERECO_CONFIRMADO";
            case ADDRESS_REJECTED -> "ENDERECO_CONTESTADO";
            case ADDRESS_INFORMED -> "ENDERECO_INFORMADO";
            case VISIT_KEPT -> "VISITA_MANTIDA";
            case ATTENDED -> "ATENDIMENTO_CONCLUIDO";
        };
    }

    public static String of(Shift shift) {
        if (shift == null) {
            return null;
        }
        return shift == Shift.MORNING ? "MANHA" : "TARDE";
    }

    public static Shift toShift(String column) {
        if (column == null) {
            return null;
        }
        return switch (column) {
            case "MANHA" -> Shift.MORNING;
            case "TARDE" -> Shift.AFTERNOON;
            default -> throw new IllegalStateException("Unknown shift: " + column);
        };
    }

    public static InstallationStatus toStatus(String column) {
        return Arrays.stream(InstallationStatus.values())
                .filter(status -> of(status).equals(column))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown status: " + column));
    }

    public static ConversationStep toStep(String column) {
        return Arrays.stream(ConversationStep.values())
                .filter(step -> of(step).equals(column))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown step: " + column));
    }
}
