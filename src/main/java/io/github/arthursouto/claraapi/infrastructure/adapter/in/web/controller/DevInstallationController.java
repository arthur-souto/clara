package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.application.port.in.RegisterInstallationUseCase;
import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.request.RegisterInstallationRequest;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.response.RegisterInstallationResponse;
import io.github.arthursouto.claraapi.infrastructure.config.TelegramProperties;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "clara.dev-endpoints.enabled", havingValue = "true")
public class DevInstallationController {

    private final RegisterInstallationUseCase registerInstallation;

    private final String botUsername;

    public DevInstallationController(
            RegisterInstallationUseCase registerInstallation, TelegramProperties properties) {
        this.registerInstallation = registerInstallation;
        this.botUsername = properties.botUsername();
    }

    @PostMapping("/dev/installations")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterInstallationResponse register(
            @Valid @RequestBody RegisterInstallationRequest request,
            @RequestParam(defaultValue = "false") boolean asUrl) {
        if (asUrl && (botUsername == null || botUsername.isBlank())) {
            throw new BusinessRuleException("TELEGRAM_BOT_USERNAME must be set to return the url");
        }
        InvitationCode code = registerInstallation.register(new NewInstallation(
                request.customerName(), request.phone(), request.address(), request.date(), request.shift()));
        return asUrl
                ? new RegisterInstallationResponse(null, "https://t.me/" + botUsername + "?start=" + code.value())
                : new RegisterInstallationResponse(code.value(), null);
    }
}
