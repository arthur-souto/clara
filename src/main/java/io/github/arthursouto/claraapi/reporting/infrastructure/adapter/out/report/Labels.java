package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import io.github.arthursouto.claraapi.scheduling.domain.model.PhotoStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.Dispatch;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.FollowUp;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;

final class Labels {

    static final String MORNING = "Manhã";
    static final String AFTERNOON = "Tarde";

    private Labels() {
    }

    static final String YES = "Sim";
    static final String NO = "Não";

    static String yesNo(boolean value) {
        return value ? YES : NO;
    }

    static String of(Dispatch dispatch) {
        return switch (dispatch) {
            case GO -> "Pode ir";
            case CALL -> "Ligar antes";
            case STAY -> "Não vá";
        };
    }

    static String of(VisitResult result) {
        if (result == null) {
            return null;
        }
        return switch (result) {
            case DONE -> "Realizada";
            case CUSTOMER_ABSENT -> "Perdida: cliente ausente";
            case SITE_NOT_READY -> "Perdida: local sem condições";
            case WRONG_ADDRESS -> "Perdida: endereço errado";
            case OTHER -> "Perdida: outro motivo";
        };
    }

    static String answered(Boolean answer) {
        return answer == null ? null : yesNo(answer);
    }

    static String of(PhotoStatus status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case PENDING -> "Aguardando análise";
            case APPROVED -> "Aprovada";
            case REJECTED -> "Reprovada";
        };
    }

    static String of(Shift shift) {
        if (shift == null) {
            return null;
        }
        return shift == Shift.MORNING ? MORNING : AFTERNOON;
    }

    static String of(AppointmentOutcome outcome) {
        return switch (outcome) {
            case CONFIRMED -> "Confirmado";
            case RESCHEDULE_REQUESTED -> "Pediu reagendamento";
            case CANCELLATION_REQUESTED -> "Pediu cancelamento";
            case IN_SERVICE -> "Em atendimento";
            case NO_ANSWER -> "Sem resposta";
            case PENDING -> "Aguardando resposta";
        };
    }

    static String of(FollowUp followUp) {
        return switch (followUp) {
            case FINISH_CHANGE -> "Ligar: pediu para cancelar ou remarcar e não terminou";
            case CONFIRM_BY_PHONE -> "Ligar antes da visita: sem confirmação";
            case HANDLE_CANCELLATION -> "Suspender a visita e tentar reter o cliente";
            case ARRANGE_NEW_DATE -> "Confirmar a nova data e turno com o cliente";
            case RETURN_CONTACT -> "Retornar o contato: o bot não entendeu";
            case CHASE_ANSWER -> "Cobrar a resposta";
            case WAIT_FOR_ANSWER -> "Aguardar a resposta";
        };
    }

    static String of(FollowUp.Priority priority) {
        return switch (priority) {
            case HIGH -> "Alta";
            case MEDIUM -> "Média";
            case LOW -> "Baixa";
        };
    }
}
