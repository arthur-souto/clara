package io.github.arthursouto.claraapi.infrastructure.logging;

public record ReportLog(String from, String to, String outcome, int bytes) {
}
