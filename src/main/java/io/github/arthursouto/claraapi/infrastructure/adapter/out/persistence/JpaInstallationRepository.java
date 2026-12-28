package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.domain.model.Reschedule;
import io.github.arthursouto.claraapi.domain.model.Appointment;
import java.util.List;
import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.Movement;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.entity.InstallationEntity;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.repository.CustomerJpaRepository;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.repository.InstallationJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;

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
        return installations.lockByInviteCode(code.value()).map(JpaInstallationRepository::toDomain);
    }

    @Override
    public Optional<Installation> findActiveByChat(ChatId chatId) {
        // Only the last one the chat was asked about: an extra "1" must not answer an older conversation.
        return installations.findLastAskedByChatId(chatId.value(), Limit.of(1)).stream()
                .findFirst()
                .map(JpaInstallationRepository::toDomain)
                .filter(installation -> installation.step() != ConversationStep.FINISHED);
    }

    @Override
    public void save(Installation installation, Movement movement) {
        if (installation.chatId() != null) {
            linkChat(installation);
        }
        Reschedule proposal = installation.reschedule();
        installations.updateState(
                installation.code().value(),
                ConversationColumns.of(installation.status()),
                ConversationColumns.of(installation.step()),
                proposal == null ? null : proposal.date(),
                proposal == null ? null : ConversationColumns.of(proposal.shift()));
        MovementRecorder.record(installations, installation.code().value(), movement);
    }

    @Override
    public List<Appointment> findAllByChat(ChatId chatId) {
        return installations.findAllByChatId(chatId.value()).stream()
                .map(entity -> new Appointment(entity.getId(), toDomain(entity)))
                .toList();
    }

    @Override
    public Optional<Installation> findByNumber(ChatId chatId, long number) {
        return installations.lockByIdAndChatId(number, chatId.value()).map(JpaInstallationRepository::toDomain);
    }

    @Override
    public void scheduleAgain(InvitationCode original, InvitationCode code, Reschedule when) {
        InstallationEntity replaced = installations.findByInviteCode(original.value()).orElseThrow();
        installations.save(new InstallationEntity(
                replaced.getCustomer(), code.value(), when.date(), ConversationColumns.of(when.shift()),
                replaced.getId()));
        MovementRecorder.record(installations, code.value(), Movement.REGISTERED);
    }

    @Override
    public void recordAnswer(InvitationCode code, CustomerAnswer answer) {
        installations.insertAnswer(
                code.value(),
                ConversationColumns.of(answer.type()),
                answer.reason(),
                answer.newDate(),
                ConversationColumns.of(answer.newShift()));
    }

    private void linkChat(Installation installation) {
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
                ConversationColumns.toShift(entity.getShift()),
                chatId == null ? null : new ChatId(chatId),
                ConversationColumns.toStatus(entity.getStatus()),
                ConversationColumns.toStep(entity.getStep()),
                entity.getNewDate() == null
                        ? null
                        : new Reschedule(entity.getNewDate(), ConversationColumns.toShift(entity.getNewShift())));
    }
}
