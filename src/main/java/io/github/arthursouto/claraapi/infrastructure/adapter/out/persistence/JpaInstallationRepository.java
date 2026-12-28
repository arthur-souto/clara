package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.domain.model.Check;
import org.springframework.jdbc.core.simple.JdbcClient;
import io.github.arthursouto.claraapi.domain.model.Location;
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

    private static final String CUSTOMER_OF_CODE =
            " where id = (select cliente_id from instalacao where codigo_convite = :code)";

    private final InstallationJpaRepository installations;
    private final JdbcClient jdbc;
    private final CustomerJpaRepository customers;

    public JpaInstallationRepository(InstallationJpaRepository installations, CustomerJpaRepository customers, JdbcClient jdbc) {
        this.jdbc = jdbc;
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
    public boolean knowsPlace(InvitationCode code) {
        return jdbc.sql("""
                select count(*) from instalacao i join cliente c on c.id = i.cliente_id
                 where i.codigo_convite = :code and (c.latitude is not null or c.ponto_referencia is not null)""")
                .param("code", code.value())
                .query(Long.class)
                .single() > 0;
    }

    @Override
    public Optional<String> addressOf(InvitationCode code) {
        return jdbc.sql("""
                select c.endereco from instalacao i join cliente c on c.id = i.cliente_id
                 where i.codigo_convite = :code and trim(c.endereco) <> ''""")
                .param("code", code.value())
                .query(String.class)
                .optional();
    }

    @Override
    public void saveAddressAnswer(InvitationCode code, boolean right) {
        jdbc.sql("update instalacao set endereco_confirmado = :right where codigo_convite = :code")
                .param("right", right)
                .param("code", code.value())
                .update();
        if (!right) {
            jdbc.sql("update cliente set latitude = null, longitude = null, ponto_referencia = null"
                            + CUSTOMER_OF_CODE)
                    .param("code", code.value())
                    .update();
        }
    }

    @Override
    public void saveNewAddress(InvitationCode code, String address) {
        jdbc.sql("update instalacao set endereco_informado = :address where codigo_convite = :code")
                .param("address", address)
                .param("code", code.value())
                .update();
    }

    @Override
    public void saveLocation(InvitationCode code, Location location) {
        jdbc.sql("update cliente set latitude = :latitude, longitude = :longitude" + CUSTOMER_OF_CODE)
                .param("latitude", location.latitude())
                .param("longitude", location.longitude())
                .param("code", code.value())
                .update();
    }

    @Override
    public void saveLandmark(InvitationCode code, String landmark) {
        jdbc.sql("update cliente set ponto_referencia = :landmark" + CUSTOMER_OF_CODE)
                .param("landmark", landmark)
                .param("code", code.value())
                .update();
    }

    @Override
    public void saveCheck(InvitationCode code, Check check, boolean answer) {
        String column = switch (check) {
            case ADULT_PRESENT -> "adulto_presente";
            case POWER_OUTLET -> "ponto_energia";
            case ACCESS -> "acesso_liberado";
        };
        jdbc.sql("update instalacao set " + column + " = :answer where codigo_convite = :code")
                .param("answer", answer)
                .param("code", code.value())
                .update();
    }

    @Override
    public void savePhoto(InvitationCode code, String photoId) {
        jdbc.sql("update instalacao set foto_id = :photo, foto_situacao = 'PENDENTE' where codigo_convite = :code")
                .param("photo", photoId)
                .param("code", code.value())
                .update();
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
