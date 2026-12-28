package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.RegisterInstallationUseCase;
import io.github.arthursouto.claraapi.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.NewInstallation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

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
        InvitationCode code = new InvitationCode(UUID.randomUUID().toString().replace("-", ""));
        return transaction.execute(() -> {
            registry.register(installation, code);
            return code;
        });
    }
}
