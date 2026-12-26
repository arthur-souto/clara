package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RegisterInstallationResponse(String code, String url) {
}
