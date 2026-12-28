package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

final class Sql {

    private Sql() {
    }

    /** A pattern for "contains": what was typed is searched as it is, not as a pattern. */
    static String contains(String text) {
        return "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
