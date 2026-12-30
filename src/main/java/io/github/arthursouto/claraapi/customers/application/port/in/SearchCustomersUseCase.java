package io.github.arthursouto.claraapi.customers.application.port.in;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerSuggestion;

public interface SearchCustomersUseCase {

    /** Customers whose name contains the text, ignoring case and accents. Short texts return nothing. */
    PageResult<CustomerSuggestion> search(String text, PageQuery page);
}
