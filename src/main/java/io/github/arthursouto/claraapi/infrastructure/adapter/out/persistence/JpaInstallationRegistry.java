package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.domain.model.Shift;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.entity.CustomerEntity;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.entity.InstallationEntity;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.repository.CustomerJpaRepository;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.repository.InstallationJpaRepository;

public class JpaInstallationRegistry implements InstallationRegistry {

    private final InstallationJpaRepository installations;
    private final CustomerJpaRepository customers;

    public JpaInstallationRegistry(InstallationJpaRepository installations, CustomerJpaRepository customers) {
        this.installations = installations;
        this.customers = customers;
    }

    @Override
    public void register(NewInstallation installation, InvitationCode code) {
        CustomerEntity customer = customers.findByPhone(installation.phone())
                .orElseGet(() -> customers.save(new CustomerEntity(
                        installation.customerName(), installation.phone(), installation.address())));
        installations.save(new InstallationEntity(
                customer, code.value(), installation.date(), toColumn(installation.shift())));
    }

    private static String toColumn(Shift shift) {
        return switch (shift) {
            case MORNING -> "MANHA";
            case AFTERNOON -> "TARDE";
        };
    }
}
