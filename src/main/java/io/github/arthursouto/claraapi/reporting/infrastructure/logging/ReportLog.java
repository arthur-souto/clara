package io.github.arthursouto.claraapi.reporting.infrastructure.logging;

public record ReportLog(String from, String to, String outcome, int bytes) {
}
