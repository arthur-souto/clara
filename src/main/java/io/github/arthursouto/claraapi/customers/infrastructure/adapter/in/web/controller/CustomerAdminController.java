package io.github.arthursouto.claraapi.customers.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.application.port.in.ManageCustomersUseCase;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerImportResult;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.in.web.request.CustomerRequest;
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

/** Customer management. The use case refuses whoever is not an administrator. */
@RestController
@RequestMapping("/api/admin")
public class CustomerAdminController {

    private static final int MAX_FILE_BYTES = 1024 * 1024;
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ManageCustomersUseCase customers;

    public CustomerAdminController(ManageCustomersUseCase customers) {
        this.customers = customers;
    }

    @GetMapping("/customers")
    public ResponseEntity<PageResult<CustomerAccount>> list(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean onlyMessaged,
            @RequestParam(defaultValue = "false") boolean onlyTest,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(customers.list(actor.id(), q, onlyMessaged, onlyTest, new PageQuery(page, size)));
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerAccount create(
            @AuthenticationPrincipal AuthenticatedUser actor, @Valid @RequestBody CustomerRequest request) {
        return customers.create(actor.id(), request.toData());
    }

    @PutMapping("/customers/{id}")
    public CustomerAccount update(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable long id,
            @Valid @RequestBody CustomerRequest request) {
        return customers.update(actor.id(), id, request.toData());
    }

    @DeleteMapping("/customers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable long id) {
        customers.delete(actor.id(), id);
    }

    @GetMapping("/customers.xlsx")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(XLSX))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("clientes.xlsx").build().toString())
                .body(customers.export(actor.id()));
    }

    /** The spreadsheet itself is the body. The answer is never cached. */
    @PostMapping(value = "/customers/import", consumes = XLSX)
    public ResponseEntity<CustomerImportResult> importFile(
            @AuthenticationPrincipal AuthenticatedUser actor, HttpServletRequest http) throws IOException {
        byte[] file = http.getInputStream().readNBytes(MAX_FILE_BYTES + 1);
        if (file.length > MAX_FILE_BYTES) {
            throw new ImportRejectedException(0, "FILE_TOO_LARGE");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(customers.importFile(actor.id(), file));
    }
}
