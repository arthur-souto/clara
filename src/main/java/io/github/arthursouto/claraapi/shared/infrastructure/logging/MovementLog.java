package io.github.arthursouto.claraapi.shared.infrastructure.logging;

public record MovementLog(long installationId, String movement, String status, String step) {
}
