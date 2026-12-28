package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.Activity;

import java.util.List;

public interface ActivitySource {

    List<Activity> findRecent(int limit);
}
