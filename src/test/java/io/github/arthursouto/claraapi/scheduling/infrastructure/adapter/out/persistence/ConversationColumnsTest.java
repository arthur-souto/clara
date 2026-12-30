package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The database rejects values outside its CHECK constraints, so every enum value must appear in a migration. */
class ConversationColumnsTest {

    @ParameterizedTest
    @EnumSource(InstallationStatus.class)
    void readsBackEveryStatus(InstallationStatus status) throws IOException {
        String column = ConversationColumns.of(status);

        assertThat(ConversationColumns.toStatus(column)).isEqualTo(status);
        assertThat(migrations()).contains("'" + column + "'");
    }

    @ParameterizedTest
    @EnumSource(ConversationStep.class)
    void readsBackEveryStep(ConversationStep step) throws IOException {
        String column = ConversationColumns.of(step);

        assertThat(ConversationColumns.toStep(column)).isEqualTo(step);
        assertThat(migrations()).contains("'" + column + "'");
    }

    @ParameterizedTest
    @EnumSource(Movement.class)
    void allowsEveryMovement(Movement movement) throws IOException {
        assertThat(migrations()).contains("'" + ConversationColumns.of(movement) + "'");
    }

    @ParameterizedTest
    @EnumSource(CustomerAnswer.Type.class)
    void allowsEveryAnswer(CustomerAnswer.Type type) throws IOException {
        assertThat(migrations()).contains("'" + ConversationColumns.of(type) + "'");
    }

    @Test
    void rejectsUnknownColumnValues() {
        assertThatThrownBy(() -> ConversationColumns.toStatus("X")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> ConversationColumns.toStep("X")).isInstanceOf(IllegalStateException.class);
    }

    private static String migrations() throws IOException {
        try (Stream<Path> files = Files.list(Path.of("src/main/resources/db/migration"))) {
            return files.map(ConversationColumnsTest::read).collect(Collectors.joining());
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }
}
