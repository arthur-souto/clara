package io.github.arthursouto.claraapi.messaging.domain.model;

/** What one round of proactive messages did. */
public record ConfirmationRun(int confirmations, int reminders, int unanswered, int rejected) {

    public boolean empty() {
        return confirmations + reminders + unanswered + rejected == 0;
    }
}
