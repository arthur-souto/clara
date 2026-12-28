package io.github.arthursouto.claraapi.domain.model;

/** One line of an imported spreadsheet; {@code line} is the number the person sees. */
public record UserRow(int line, UserData data) {
}
