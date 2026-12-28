package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.Activity;

import java.util.List;

public interface ListActivitiesUseCase {

    /** The latest movements, newest first. */
    List<Activity> recent(int limit);
}
