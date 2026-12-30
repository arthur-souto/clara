package io.github.arthursouto.claraapi.reporting.application.usecase;

import io.github.arthursouto.claraapi.reporting.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.reporting.application.port.out.ActivitySource;
import io.github.arthursouto.claraapi.reporting.domain.model.Activity;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;

public class ListActivitiesService implements ListActivitiesUseCase {

    private final ActivitySource source;

    public ListActivitiesService(ActivitySource source) {
        this.source = source;
    }

    @Override
    public PageResult<Activity> recent(PageQuery page) {
        return source.findRecent(page);
    }
}
