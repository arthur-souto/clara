package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.PageResult;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.CustomerSuggestion;

public interface CustomerDirectory {

    PageResult<CustomerSuggestion> findByName(String text, PageQuery page);
}
