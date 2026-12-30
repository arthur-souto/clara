package io.github.arthursouto.claraapi.customers.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.application.port.in.SearchCustomersUseCase;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerSuggestion;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomerController {

    private final SearchCustomersUseCase searchCustomers;

    public CustomerController(SearchCustomersUseCase searchCustomers) {
        this.searchCustomers = searchCustomers;
    }

    @GetMapping("/api/customers")
    public ResponseEntity<PageResult<CustomerSuggestion>> search(
            @RequestParam @Size(max = 120) String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "8") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(searchCustomers.search(name, new PageQuery(page, size)));
    }
}
