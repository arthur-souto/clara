package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.scheduling.application.port.in.ImportInstallationsUseCase;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationImportResult;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.AuthenticatedUser;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Installations from a spreadsheet. The use case refuses whoever is not an administrator. */
@RestController
@RequestMapping("/api/admin/installations")
public class InstallationAdminController {

    private static final int MAX_FILE_BYTES = 1024 * 1024;
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ImportInstallationsUseCase installations;
    private final String botUsername;

    public InstallationAdminController(ImportInstallationsUseCase installations, TelegramProperties properties) {
        this.installations = installations;
        this.botUsername = properties.botUsername();
    }

    @GetMapping("/template.xlsx")
    public ResponseEntity<byte[]> template(@AuthenticationPrincipal AuthenticatedUser actor) {
        return file("instalacoes.xlsx", installations.template(actor.id()));
    }

    /** The spreadsheet itself is the body. */
    @PostMapping(value = "/import", consumes = XLSX)
    public InstallationImportResult importFile(
            @AuthenticationPrincipal AuthenticatedUser actor, HttpServletRequest http) throws IOException {
        byte[] file = http.getInputStream().readNBytes(MAX_FILE_BYTES + 1);
        if (file.length > MAX_FILE_BYTES) {
            throw new ImportRejectedException(0, "FILE_TOO_LARGE");
        }
        return installations.importFile(actor.id(), file);
    }

    @GetMapping("/invitations.xlsx")
    public ResponseEntity<byte[]> invitations(@AuthenticationPrincipal AuthenticatedUser actor) {
        if (botUsername == null || botUsername.isBlank()) {
            throw new BusinessRuleException("TELEGRAM_BOT_USERNAME must be set to return the url");
        }
        return file("convites.xlsx", installations.invitations(
                actor.id(), code -> "https://t.me/" + botUsername + "?start=" + code.value()));
    }

    private static ResponseEntity<byte[]> file(String name, byte[] content) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(XLSX))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(content);
    }
}
