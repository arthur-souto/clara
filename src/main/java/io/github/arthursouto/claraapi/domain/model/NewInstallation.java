package io.github.arthursouto.claraapi.domain.model;

import io.github.arthursouto.claraapi.domain.exceptions.InvalidInstallationException;

import java.time.LocalDate;

public record NewInstallation(String customerName, String phone, String address, LocalDate date, Shift shift) {

    public NewInstallation {
        if (isBlank(customerName) || isBlank(phone) || isBlank(address) || date == null || shift == null) {
            throw new InvalidInstallationException("Installation requires name, phone, address, date and shift");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
