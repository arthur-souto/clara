package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.application.port.out.ActivitySource;
import io.github.arthursouto.claraapi.domain.model.Activity;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.PageResult;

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
