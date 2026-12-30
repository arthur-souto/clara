package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.repository;

import java.time.LocalDate;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.entity.InstallationEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InstallationJpaRepository extends JpaRepository<InstallationEntity, Long> {

    @Query("select i from InstallationEntity i join fetch i.customer where i.inviteCode = :code")
    Optional<InstallationEntity> findByInviteCode(@Param("code") String code);

    /** Locked so that reopening the link cannot overwrite an answer being saved at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InstallationEntity i join fetch i.customer where i.inviteCode = :code")
    Optional<InstallationEntity> lockByInviteCode(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from InstallationEntity i join fetch i.customer c
             where c.chatId = :chatId
               and i.step <> 'NAO_INICIADA'
             order by i.interactedAt desc nulls last, i.id desc""")
    List<InstallationEntity> findLastAskedByChatId(@Param("chatId") long chatId, Limit limit);

    @Query("""
            select i from InstallationEntity i join fetch i.customer c
             where c.chatId = :chatId
             order by i.date desc, i.id desc""")
    List<InstallationEntity> findAllByChatId(@Param("chatId") long chatId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InstallationEntity i join fetch i.customer c where i.id = :id and c.chatId = :chatId")
    Optional<InstallationEntity> lockByIdAndChatId(@Param("id") long id, @Param("chatId") long chatId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from InstallationEntity i join fetch i.customer c
             where c.whatsappId = :whatsappId
               and i.step <> 'NAO_INICIADA'
             order by i.interactedAt desc nulls last, i.id desc""")
    List<InstallationEntity> findLastAskedByWhatsappId(@Param("whatsappId") String whatsappId, Limit limit);

    @Query("""
            select i from InstallationEntity i join fetch i.customer c
             where c.whatsappId = :whatsappId
             order by i.date desc, i.id desc""")
    List<InstallationEntity> findAllByWhatsappId(@Param("whatsappId") String whatsappId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from InstallationEntity i join fetch i.customer c
             where i.id = :id and c.whatsappId = :whatsappId""")
    Optional<InstallationEntity> lockByIdAndWhatsappId(
            @Param("id") long id, @Param("whatsappId") String whatsappId);

    @Query("""
            select count(i) > 0 from InstallationEntity i
             where i.customer.phone = :phone and i.date = :date and i.shift = :shift""")
    boolean isRegistered(@Param("phone") String phone, @Param("date") LocalDate date, @Param("shift") String shift);

    @Query("""
            select i from InstallationEntity i join fetch i.customer c
             where i.status = 'PENDENTE' and i.date >= :from and c.doNotContact = false
             order by i.date, i.shift, i.id""")
    List<InstallationEntity> findPendingFrom(@Param("from") LocalDate from);

    @Modifying
    @Query("""
            update InstallationEntity i
               set i.status = :status, i.step = :step, i.newDate = :newDate, i.newShift = :newShift,
                   i.interactedAt = instant
             where i.inviteCode = :code""")
    void updateState(
            @Param("code") String code,
            @Param("status") String status,
            @Param("step") String step,
            @Param("newDate") LocalDate newDate,
            @Param("newShift") String newShift);

    @Modifying
    @Query(value = """
            insert into resposta (instalacao_id, tipo, motivo, novo_dia, novo_turno)
            select id, :type, :reason, cast(:newDate as date), :newShift from instalacao where codigo_convite = :code""", nativeQuery = true)
    void insertAnswer(
            @Param("code") String code,
            @Param("type") String type,
            @Param("reason") String reason,
            @Param("newDate") LocalDate newDate,
            @Param("newShift") String newShift);

    @Modifying
    @Query(value = """
            insert into movimentacao (instalacao_id, tipo, status, etapa)
            select id, :type, status, etapa from instalacao where codigo_convite = :code""", nativeQuery = true)
    void insertMovement(@Param("code") String code, @Param("type") String type);

    @Query(value = """
            select status as status, etapa as step from movimentacao
             where instalacao_id = :installationId
             order by id desc limit 1""", nativeQuery = true)
    MovementState findLastMovement(@Param("installationId") long installationId);

    interface MovementState {

        String getStatus();

        String getStep();
    }
}
