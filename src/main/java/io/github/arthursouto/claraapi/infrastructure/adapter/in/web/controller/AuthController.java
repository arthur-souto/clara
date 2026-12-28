package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.application.port.in.AuthenticateUseCase;
import io.github.arthursouto.claraapi.application.port.in.LogoutUseCase;
import io.github.arthursouto.claraapi.application.port.in.RefreshSessionUseCase;
import io.github.arthursouto.claraapi.domain.model.Session;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.request.RefreshTokenRequest;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.request.LoginRequest;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.response.LoginResponse;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.security.AuthenticatedUser;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.security.LoginRateLimiter;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class AuthController {

    private final AuthenticateUseCase authenticate;
    private final RefreshSessionUseCase refreshSession;
    private final LogoutUseCase logout;
    private final LoginRateLimiter limiter;
    private final RSAKey key;

    public AuthController(
            AuthenticateUseCase authenticate,
            RefreshSessionUseCase refreshSession,
            LogoutUseCase logout,
            LoginRateLimiter limiter,
            RSAKey key) {
        this.limiter = limiter;
        this.authenticate = authenticate;
        this.refreshSession = refreshSession;
        this.logout = logout;
        this.key = key;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String address = LoginRateLimiter.addressOf(http);
        limiter.attempt(address, request.email());
        Session session = authenticate.authenticate(request.email(), request.password());
        limiter.succeeded(address, request.email());
        return response(session);
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return response(refreshSession.refresh(request.refreshToken()));
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        logout.logout(request.refreshToken());
    }

    private static ResponseEntity<LoginResponse> response(Session session) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new LoginResponse(
                        session.accessToken().value(),
                        "Bearer",
                        session.accessToken().expiresIn().toSeconds(),
                        session.refreshToken(),
                        session.refreshExpiresIn().toSeconds()));
    }

    @GetMapping("/api/me")
    public AuthenticatedUser me(@AuthenticationPrincipal AuthenticatedUser user) {
        return user;
    }

    /** The public key, for other services to check the tokens. */
    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> keys() {
        return new JWKSet(key.toPublicJWK()).toJSONObject();
    }
}
