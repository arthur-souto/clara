package io.github.arthursouto.claraapi.reporting.application.port.out;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.reporting.domain.model.Activity;


public interface ActivitySource {

    PageResult<Activity> findRecent(PageQuery page);
}
