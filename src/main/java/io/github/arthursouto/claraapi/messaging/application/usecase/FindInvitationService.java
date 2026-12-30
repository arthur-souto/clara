package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.in.FindInvitationUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.out.InvitationSource;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;

public class FindInvitationService implements FindInvitationUseCase {

    private final InvitationSource source;

    public FindInvitationService(InvitationSource source) {
        this.source = source;
    }

    @Override
    public InvitationCode find(long number) {
        return source.findByNumber(number)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
    }
}
