package io.github.arthursouto.claraapi.infrastructure.logging;

public record MovementLog(long installationId, String movement, String status, String step) {
}
