package io.github.arthursouto.claraapi.customers.infrastructure.adapter.in.web.request;

import io.github.arthursouto.claraapi.customers.domain.model.CustomerData;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 20) String phone,
        @NotBlank @Size(max = 255) String address,
        boolean testCustomer,
        boolean doNotContact) {

    public CustomerData toData() {
        return new CustomerData(name, phone, address, testCustomer, doNotContact);
    }

    @Override
    public String toString() {
        return "CustomerRequest[]";
    }
}
