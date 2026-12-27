package io.github.arthursouto.claraapi.infrastructure.adapter.out.report;

import io.github.arthursouto.claraapi.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.domain.model.FollowUp;
import io.github.arthursouto.claraapi.domain.model.Shift;

final class Labels {

    static final String MORNING = "Manhã";
    static final String AFTERNOON = "Tarde";

    private Labels() {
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
