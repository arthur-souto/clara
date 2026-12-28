package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.application.port.out.ActivitySource;
import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.model.Activity;

import java.util.List;

public class ListActivitiesService implements ListActivitiesUseCase {

    static final int MAX_LIMIT = 100;

    private final ActivitySource source;

    public ListActivitiesService(ActivitySource source) {
        this.source = source;
    }

    @Override
    public List<Activity> recent(int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessRuleException("The limit must be between 1 and " + MAX_LIMIT);
        }
        return source.findRecent(limit);
    }
}
