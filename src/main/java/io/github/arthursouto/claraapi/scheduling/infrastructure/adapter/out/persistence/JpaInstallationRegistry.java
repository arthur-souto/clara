package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.messaging.domain.model.PendingInvitation;
import java.time.LocalDate;
import java.util.List;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.entity.CustomerEntity;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.entity.InstallationEntity;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.repository.CustomerJpaRepository;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.repository.InstallationJpaRepository;

public class JpaInstallationRegistry implements InstallationRegistry {

    private final InstallationJpaRepository installations;
    private final CustomerJpaRepository customers;

    public JpaInstallationRegistry(InstallationJpaRepository installations, CustomerJpaRepository customers) {
        this.installations = installations;
        this.customers = customers;
    }

    @Override
    public void register(NewInstallation installation, InvitationCode code) {
        customers.insertOrUpdate(installation.customerName(), installation.phone(), installation.address());
        CustomerEntity customer = customers.findByPhone(installation.phone()).orElseThrow();
        installations.save(new InstallationEntity(
                customer, code.value(), installation.date(), toColumn(installation.shift())));
        MovementRecorder.record(installations, code.value(), Movement.REGISTERED);
    }

    @Override
    public boolean isRegistered(String phone, LocalDate date, Shift shift) {
        return installations.isRegistered(phone, date, toColumn(shift));
    }

    @Override
    public List<PendingInvitation> pendingInvitations(LocalDate from) {
        return installations.findPendingFrom(from).stream()
                .map(found -> new PendingInvitation(
                        found.getCustomer().getName(),
                        found.getCustomer().getPhone(),
                        found.getDate(),
                        "MANHA".equals(found.getShift()) ? Shift.MORNING : Shift.AFTERNOON,
                        new InvitationCode(found.getInviteCode()),
                        found.getCustomer().getChatId() != null))
                .toList();
    }

    private static String toColumn(Shift shift) {
        return switch (shift) {
            case MORNING -> "MANHA";
            case AFTERNOON -> "TARDE";
        };
    }
}
