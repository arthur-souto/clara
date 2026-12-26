package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.Shift;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.entity.InstallationEntity;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.repository.CustomerJpaRepository;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.repository.InstallationJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

public class JpaInstallationRepository implements InstallationRepository {

    private final InstallationJpaRepository installations;
    private final CustomerJpaRepository customers;

    public JpaInstallationRepository(InstallationJpaRepository installations, CustomerJpaRepository customers) {
        this.installations = installations;
        this.customers = customers;
    }

    @Override
    public Optional<Installation> findByCode(InvitationCode code) {
        return installations.findByInviteCode(code.value()).map(JpaInstallationRepository::toDomain);
    }

    @Override
    public void save(Installation installation) {
        if (installation.chatId() == null) {
            return;
        }
        try {
            int updated = customers.linkChat(installation.code().value(), installation.chatId().value());
            if (updated == 0) {
                throw new ConflictException("Installation is already linked to another chat");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Chat is already linked to another customer");
        }
    }

    private static Installation toDomain(InstallationEntity entity) {
        Long chatId = entity.getCustomer().getChatId();
        return new Installation(
                new InvitationCode(entity.getInviteCode()),
                entity.getCustomer().getName(),
                entity.getDate(),
                toShift(entity.getShift()),
                chatId == null ? null : new ChatId(chatId));
    }

    private static Shift toShift(String shift) {
        return switch (shift) {
            case "MANHA" -> Shift.MORNING;
            case "TARDE" -> Shift.AFTERNOON;
            default -> throw new IllegalStateException("Unknown shift: " + shift);
        };
    }
}
