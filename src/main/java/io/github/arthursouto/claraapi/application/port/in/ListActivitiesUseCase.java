package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.PageResult;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.Activity;


public interface ListActivitiesUseCase {

    /** The latest movements, newest first. */
    PageResult<Activity> recent(PageQuery page);
}
