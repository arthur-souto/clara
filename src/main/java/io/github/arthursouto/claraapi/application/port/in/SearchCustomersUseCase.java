package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.CustomerSuggestion;
import java.util.List;

public interface SearchCustomersUseCase {

    /** Customers whose name contains the text, ignoring case and accents. Short texts return nothing. */
    List<CustomerSuggestion> search(String text);
}
