package io.github.arthursouto.claraapi.domain.model;

import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.exceptions.InvalidInstallationException;

import java.time.LocalDate;

public record Installation(InvitationCode code, String customerName, LocalDate date, Shift shift, ChatId chatId) {

    public Installation {
        if (code == null || date == null || shift == null) {
            throw new InvalidInstallationException("Installation requires code, date and shift");
        }
        if (customerName == null || customerName.isBlank()) {
            throw new InvalidInstallationException("Customer name must not be empty");
        }
    }

    public Installation linkTo(ChatId target) {
        if (chatId != null && !chatId.equals(target)) {
            throw new ConflictException("Installation is already linked to another chat");
        }
        return new Installation(code, customerName, date, shift, target);
    }
}
