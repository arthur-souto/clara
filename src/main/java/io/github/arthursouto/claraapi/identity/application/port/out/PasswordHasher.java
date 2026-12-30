package io.github.arthursouto.claraapi.identity.application.port.out;

public interface PasswordHasher {

    String hash(String password);

    boolean matches(String password, String hash);
}
