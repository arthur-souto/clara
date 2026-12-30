package io.github.arthursouto.claraapi.scheduling.domain.model;

/** An installation as the customer sees it in their list, identified by a number they can pick. */
public record Appointment(long number, Installation installation) {

    public boolean pending() {
        return installation.status() == InstallationStatus.PENDING
                || installation.status() == InstallationStatus.NO_ANSWER;
    }
}
