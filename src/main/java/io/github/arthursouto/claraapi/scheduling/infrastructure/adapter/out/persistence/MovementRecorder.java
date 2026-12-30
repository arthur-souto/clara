package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.repository.InstallationJpaRepository;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.MovementLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Appends a movement with the current state of the installation and logs it once committed. */
final class MovementRecorder {

    private static final Logger LOGGER = LoggerFactory.getLogger(MovementRecorder.class);

    private MovementRecorder() {
    }

    static void record(InstallationJpaRepository installations, String code, Movement movement) {
        String type = ConversationColumns.of(movement);
        installations.insertMovement(code, type);
        installations.findByInviteCode(code).ifPresent(entity -> {
            // The state was just written by a bulk update, so it is read back from the movement itself.
            var state = installations.findLastMovement(entity.getId());
            MovementLog log = new MovementLog(entity.getId(), type, state.getStatus(), state.getStep());
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    JsonLog.info(LOGGER, "Movement saved", "movement", log);
                }
            });
        });
    }
}
