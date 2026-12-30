package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request.PhotoReviewRequest;
import io.github.arthursouto.claraapi.scheduling.application.port.in.ReviewPhotoUseCase;

@RestController
public class PhotoController {

    private final ReviewPhotoUseCase reviewPhoto;

    public PhotoController(ReviewPhotoUseCase reviewPhoto) {
        this.reviewPhoto = reviewPhoto;
    }

    @GetMapping("/api/appointments/{number}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable long number) {
        // Telegram sends photos as JPEG.
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .body(reviewPhoto.photo(number));
    }

    @PutMapping("/api/appointments/{number}/photo-review")
    public ResponseEntity<Void> review(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable long number,
            @Valid @RequestBody PhotoReviewRequest request) {
        reviewPhoto.review(actor.id(), number, request.approved());
        return ResponseEntity.noContent().build();
    }
}
