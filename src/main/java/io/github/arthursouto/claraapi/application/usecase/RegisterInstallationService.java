package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.RegisterInstallationUseCase;
import io.github.arthursouto.claraapi.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.NewInstallation;

import java.util.UUID;

public class RegisterInstallationService implements RegisterInstallationUseCase {

    private final InstallationRegistry registry;
    private final TransactionRunner transaction;

    public RegisterInstallationService(InstallationRegistry registry, TransactionRunner transaction) {
        this.registry = registry;
        this.transaction = transaction;
    }

    @Override
    public InvitationCode register(NewInstallation installation) {
        InvitationCode code = new InvitationCode(UUID.randomUUID().toString().replace("-", ""));
        return transaction.execute(() -> {
            registry.register(installation, code);
            return code;
        });
    }
}
