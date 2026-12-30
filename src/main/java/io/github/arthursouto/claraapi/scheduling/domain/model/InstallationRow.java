package io.github.arthursouto.claraapi.scheduling.domain.model;

/** One line of an imported spreadsheet, as typed; {@code line} is the number the person sees. */
public record InstallationRow(int line, String name, String phone, String address, String date, String shift) {

    @Override
    public String toString() {
        return "InstallationRow[line=" + line + "]";
    }
}
