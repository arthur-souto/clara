package io.github.arthursouto.claraapi.shared.domain.exceptions;

import java.util.List;

/** Nothing was imported; every problem found is listed. */
public class ImportRejectedException extends DomainException {

    /** A machine readable reason for a line; line 0 means the whole file. */
    public record Problem(int line, String reason) {
    }

    private final transient List<Problem> problems;

    public ImportRejectedException(List<Problem> problems) {
        super("The spreadsheet was not imported");
        this.problems = List.copyOf(problems);
    }

    public ImportRejectedException(int line, String reason) {
        this(List.of(new Problem(line, reason)));
    }

    public List<Problem> problems() {
        return problems;
    }
}
