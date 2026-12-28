package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.SearchCustomersUseCase;
import io.github.arthursouto.claraapi.application.port.out.CustomerDirectory;
import io.github.arthursouto.claraapi.domain.model.CustomerSuggestion;
import java.util.List;

public class SearchCustomersService implements SearchCustomersUseCase {

    static final int MIN_LENGTH = 2;
    static final int LIMIT = 8;

    private final CustomerDirectory customers;

    public SearchCustomersService(CustomerDirectory customers) {
        this.customers = customers;
    }

    @Override
    public List<CustomerSuggestion> search(String text) {
        String name = text.strip();
        return name.length() < MIN_LENGTH ? List.of() : customers.findByName(name, LIMIT);
    }
}
