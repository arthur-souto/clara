package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.application.port.in.SearchCustomersUseCase;
import io.github.arthursouto.claraapi.domain.model.CustomerSuggestion;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
public class CustomerController {

    private final SearchCustomersUseCase searchCustomers;

    public CustomerController(SearchCustomersUseCase searchCustomers) {
        this.searchCustomers = searchCustomers;
    }

    @GetMapping("/api/customers")
    public ResponseEntity<List<CustomerSuggestion>> search(@RequestParam @Size(max = 120) String name) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(searchCustomers.search(name));
    }
}
