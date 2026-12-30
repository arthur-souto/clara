package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.identity.application.port.in.ManageUsersUseCase;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.identity.domain.model.ImportResult;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.request.UserRequest;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.io.IOException;
import java.util.UUID;

/** User management. The use case refuses whoever is not an administrator. */
@RestController
@RequestMapping("/api/admin")
public class UserAdminController {

    private static final int MAX_FILE_BYTES = 1024 * 1024;
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ManageUsersUseCase users;

    public UserAdminController(ManageUsersUseCase users) {
        this.users = users;
    }

    @GetMapping("/users")
    public ResponseEntity<PageResult<UserAccount>> list(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean onlyTest,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(users.list(actor.id(), q, onlyTest, new PageQuery(page, size)));
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserAccount create(
            @AuthenticationPrincipal AuthenticatedUser actor, @Valid @RequestBody UserRequest request) {
        return users.create(actor.id(), request.toData());
    }

    @PutMapping("/users/{id}")
    public UserAccount update(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id,
            @Valid @RequestBody UserRequest request) {
        return users.update(actor.id(), id, request.toData());
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID id) {
        users.delete(actor.id(), id);
    }

    @GetMapping("/users.xlsx")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(XLSX))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("usuarios.xlsx").build().toString())
                .body(users.export(actor.id()));
    }

    /** The spreadsheet itself is the body. The answer may carry generated passwords, so it is never cached. */
    @PostMapping(value = "/users/import", consumes = XLSX)
    public ResponseEntity<ImportResult> importFile(
            @AuthenticationPrincipal AuthenticatedUser actor, HttpServletRequest http) throws IOException {
        byte[] file = http.getInputStream().readNBytes(MAX_FILE_BYTES + 1);
        if (file.length > MAX_FILE_BYTES) {
            throw new ImportRejectedException(0, "FILE_TOO_LARGE");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(users.importFile(actor.id(), file));
    }
}
