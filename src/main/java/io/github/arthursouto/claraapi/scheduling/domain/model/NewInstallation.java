package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.exceptions.InvalidInstallationException;

import java.time.LocalDate;

public record NewInstallation(String customerName, String phone, String address, LocalDate date, Shift shift) {

    public NewInstallation {
        if (isBlank(customerName) || isBlank(phone) || isBlank(address) || date == null || shift == null) {
            throw new InvalidInstallationException("Installation requires name, phone, address, date and shift");
        }
        // The database cannot store the NUL character.
        if ((customerName + phone + address).indexOf('\0') >= 0) {
            throw new InvalidInstallationException("Name, phone and address must not contain the NUL character");
        }
        if (date.getYear() < 2000 || date.getYear() > 2100) {
            throw new InvalidInstallationException("The installation date must be between 2000 and 2100");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
