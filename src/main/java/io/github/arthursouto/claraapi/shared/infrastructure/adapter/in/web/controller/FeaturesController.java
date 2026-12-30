package io.github.arthursouto.claraapi.shared.infrastructure.adapter.in.web.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Tells the front end which screens this instance supports. */
@RestController
public class FeaturesController {

    private final boolean devEndpoints;

    public FeaturesController(@Value("${clara.dev-endpoints.enabled:false}") boolean devEndpoints) {
        this.devEndpoints = devEndpoints;
    }

    @GetMapping("/api/features")
    public Map<String, Boolean> features() {
        return Map.of("devEndpoints", devEndpoints);
    }
}
