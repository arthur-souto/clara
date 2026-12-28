package io.github.arthursouto.claraapi.domain.model;

/** One line of an imported spreadsheet; {@code line} is the number the person sees. */
public record CustomerRow(int line, CustomerData data) {
}
