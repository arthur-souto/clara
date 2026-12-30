package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.response;

public record LoginResponse(
        String accessToken, String tokenType, long expiresIn, String refreshToken, long refreshExpiresIn) {

    @Override
    public String toString() {
        return "LoginResponse[]";
    }
}
