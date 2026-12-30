package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.scheduling.application.port.in.RegisterInstallationUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;

import java.time.Clock;
import java.time.LocalDate;

public class RegisterInstallationService implements RegisterInstallationUseCase {

    private final InstallationRegistry registry;
    private final TransactionRunner transaction;

    private final Clock clock;

    public RegisterInstallationService(InstallationRegistry registry, TransactionRunner transaction, Clock clock) {
        this.clock = clock;
        this.registry = registry;
        this.transaction = transaction;
    }

    @Override
    public InvitationCode register(NewInstallation installation) {
        if (installation.date().isBefore(LocalDate.now(clock))) {
            throw new BusinessRuleException("The installation date must not be in the past");
        }
        InvitationCode code = InvitationCode.random();
        return transaction.execute(() -> {
            registry.register(installation, code);
            return code;
        });
    }
}
