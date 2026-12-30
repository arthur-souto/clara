package io.github.arthursouto.claraapi.customers.domain.model;

/** A registered customer, offered to fill in a new installation. */
public record CustomerSuggestion(String name, String phone, String address) {
}
