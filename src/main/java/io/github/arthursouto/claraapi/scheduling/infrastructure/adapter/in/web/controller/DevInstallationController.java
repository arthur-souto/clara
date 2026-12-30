package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.application.port.in.FindInvitationUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.in.RegisterInstallationUseCase;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request.RegisterInstallationRequest;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.response.RegisterInstallationResponse;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "clara.dev-endpoints.enabled", havingValue = "true")
public class DevInstallationController {

    private final RegisterInstallationUseCase registerInstallation;

    private final FindInvitationUseCase findInvitation;

    private final String botUsername;

    public DevInstallationController(
            RegisterInstallationUseCase registerInstallation,
            FindInvitationUseCase findInvitation,
            TelegramProperties properties) {
        this.findInvitation = findInvitation;
        this.registerInstallation = registerInstallation;
        this.botUsername = properties.botUsername();
    }

    @PostMapping("/dev/installations")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterInstallationResponse register(
            @Valid @RequestBody RegisterInstallationRequest request,
            @RequestParam(defaultValue = "false") boolean asUrl) {
        if (asUrl) {
            requireBotUsername();
        }
        InvitationCode code = registerInstallation.register(new NewInstallation(
                request.customerName(), request.phone(), request.address(), request.date(), request.shift()));
        return asUrl
                ? new RegisterInstallationResponse(null, url(code))
                : new RegisterInstallationResponse(code.value(), null);
    }

    /** Gets the invitation link again, for when it was not copied at registration. */
    @GetMapping("/dev/installations/{number}/invite")
    public RegisterInstallationResponse invite(@PathVariable long number) {
        requireBotUsername();
        return new RegisterInstallationResponse(null, url(findInvitation.find(number)));
    }

    private void requireBotUsername() {
        if (botUsername == null || botUsername.isBlank()) {
            throw new BusinessRuleException("TELEGRAM_BOT_USERNAME must be set to return the url");
        }
    }

    private String url(InvitationCode code) {
        return "https://t.me/" + botUsername + "?start=" + code.value();
    }
}
