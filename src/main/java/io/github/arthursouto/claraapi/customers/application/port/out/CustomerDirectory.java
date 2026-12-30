package io.github.arthursouto.claraapi.customers.application.port.out;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerSuggestion;

public interface CustomerDirectory {

    PageResult<CustomerSuggestion> findByName(String text, PageQuery page);
}
