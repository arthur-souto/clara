package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.domain.model.PageResult;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.application.port.in.SearchCustomersUseCase;
import io.github.arthursouto.claraapi.application.port.out.CustomerDirectory;
import io.github.arthursouto.claraapi.domain.model.CustomerSuggestion;
import java.util.List;

public class SearchCustomersService implements SearchCustomersUseCase {

    static final int MIN_LENGTH = 2;

    private final CustomerDirectory customers;

    public SearchCustomersService(CustomerDirectory customers) {
        this.customers = customers;
    }

    @Override
    public PageResult<CustomerSuggestion> search(String text, PageQuery page) {
        String name = text.strip();
        return name.length() < MIN_LENGTH
                ? PageResult.of(List.of(), 0, page)
                : customers.findByName(name, page);
    }
}
