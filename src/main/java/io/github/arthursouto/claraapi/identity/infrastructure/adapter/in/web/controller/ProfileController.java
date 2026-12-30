package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.identity.application.port.in.ProfileUseCase;
import io.github.arthursouto.claraapi.identity.domain.model.Profile;
import io.github.arthursouto.claraapi.identity.domain.model.ProfilePhoto;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.request.ChangePasswordRequest;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.request.UpdateProfileRequest;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.AuthenticatedUser;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.LoginRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.io.IOException;

/** The signed in user's own account. The id always comes from the token, never from the request. */
@RestController
@RequestMapping("/api/me")
public class ProfileController {

    private final ProfileUseCase profiles;
    private final LoginRateLimiter limiter;

    public ProfileController(ProfileUseCase profiles, LoginRateLimiter limiter) {
        this.profiles = profiles;
        this.limiter = limiter;
    }

    @GetMapping
    public Profile me(@AuthenticationPrincipal AuthenticatedUser user) {
        return profiles.find(user.id());
    }

    @PutMapping
    public Profile update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateProfileRequest request,
            HttpServletRequest http) {
        String password = request.currentPassword();
        if (password == null) {
            return profiles.update(user.id(), request.name(), request.email(), null);
        }
        // A stolen token must not allow guessing the password here either.
        String address = LoginRateLimiter.addressOf(http);
        String account = "profile:" + user.id();
        limiter.attempt(address, account);
        Profile profile = profiles.update(user.id(), request.name(), request.email(), password);
        limiter.succeeded(address, account);
        return profile;
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest http) {
        // The same count as the e-mail change: both check the current password.
        String address = LoginRateLimiter.addressOf(http);
        String account = "profile:" + user.id();
        limiter.attempt(address, account);
        profiles.changePassword(user.id(), request.currentPassword(), request.newPassword());
        limiter.succeeded(address, account);
    }

    @GetMapping("/photo")
    public ResponseEntity<byte[]> photo(@AuthenticationPrincipal AuthenticatedUser user) {
        return profiles.photo(user.id())
                .map(photo -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(photo.contentType()))
                        .cacheControl(CacheControl.noStore())
                        .body(photo.content()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** The image itself is the body. */
    @PutMapping(value = "/photo", consumes = {"image/png", "image/jpeg", "image/webp"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePhoto(@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http)
            throws IOException {
        // Reads one byte past the limit at most, however large the upload is.
        profiles.changePhoto(user.id(), http.getInputStream().readNBytes(ProfilePhoto.MAX_BYTES + 1));
    }

    @DeleteMapping("/photo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePhoto(@AuthenticationPrincipal AuthenticatedUser user) {
        profiles.removePhoto(user.id());
    }
}
