package io.github.arthursouto.claraapi.identity.domain.model;

import java.util.List;

/** The generated passwords are shown once: only their hashes are stored. */
public record ImportResult(int created, int updated, int ignored, List<GeneratedPassword> passwords) {

    public record GeneratedPassword(String email, String password) {

        @Override
        public String toString() {
            return "GeneratedPassword[]";
        }
    }
}
