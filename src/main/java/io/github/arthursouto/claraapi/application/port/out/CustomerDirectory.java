package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.CustomerSuggestion;
import java.util.List;

public interface CustomerDirectory {

    List<CustomerSuggestion> findByName(String text, int limit);
}
