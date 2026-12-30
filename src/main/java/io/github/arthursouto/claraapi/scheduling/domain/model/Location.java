package io.github.arthursouto.claraapi.scheduling.domain.model;

public record Location(double latitude, double longitude) {

    public Location {
        if (!(latitude >= -90 && latitude <= 90 && longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("Invalid coordinates");
        }
    }
}
