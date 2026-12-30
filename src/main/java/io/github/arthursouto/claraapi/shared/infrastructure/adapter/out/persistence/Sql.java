package io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.persistence;

public final class Sql {

    private Sql() {
    }

    /** A pattern for "contains": what was typed is searched as it is, not as a pattern. */
    public static String contains(String text) {
        return "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
