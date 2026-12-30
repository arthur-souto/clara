package io.github.arthursouto.claraapi.reporting.application.port.in;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.reporting.domain.model.Activity;


public interface ListActivitiesUseCase {

    /** The latest movements, newest first. */
    PageResult<Activity> recent(PageQuery page);
}
