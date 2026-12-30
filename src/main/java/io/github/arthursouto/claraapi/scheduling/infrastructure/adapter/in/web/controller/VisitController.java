package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.scheduling.application.port.in.RecordVisitUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.in.SavingsUseCase;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.AuthenticatedUser;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.response.SavingsResponse;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request.VisitBatchRequest;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request.VisitCostRequest;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request.VisitRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VisitController {

    private final RecordVisitUseCase recordVisit;
    private final SavingsUseCase savings;

    public VisitController(RecordVisitUseCase recordVisit, SavingsUseCase savings) {
        this.recordVisit = recordVisit;
        this.savings = savings;
    }

    @PutMapping("/api/appointments/{number}/visit")
    public ResponseEntity<Void> record(@PathVariable long number, @RequestBody VisitRequest request) {
        recordVisit.record(number, request.result());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/appointments/visits")
    public ResponseEntity<Void> recordAll(@Valid @RequestBody VisitBatchRequest request) {
        recordVisit.recordAll(request.numbers(), request.result());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/savings")
    public ResponseEntity<SavingsResponse> savings(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(SavingsResponse.of(savings.between(from, to)));
    }

    @PutMapping("/api/admin/visit-cost")
    public ResponseEntity<Void> cost(
            @AuthenticationPrincipal AuthenticatedUser actor, @Valid @RequestBody VisitCostRequest request) {
        savings.setCostPerVisit(actor.id(), request.cost());
        return ResponseEntity.noContent().build();
    }
}
