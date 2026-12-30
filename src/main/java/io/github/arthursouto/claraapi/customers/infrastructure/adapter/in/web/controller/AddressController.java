package io.github.arthursouto.claraapi.customers.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.customers.application.port.in.ReviewAddressUseCase;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.AuthenticatedUser;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.in.web.request.AddressReviewRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AddressController {

    private final ReviewAddressUseCase reviewAddress;

    public AddressController(ReviewAddressUseCase reviewAddress) {
        this.reviewAddress = reviewAddress;
    }

    @PutMapping("/api/appointments/{number}/address-review")
    public ResponseEntity<Void> review(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable long number,
            @Valid @RequestBody AddressReviewRequest request) {
        reviewAddress.review(actor.id(), number, request.useNew());
        return ResponseEntity.noContent().build();
    }
}
