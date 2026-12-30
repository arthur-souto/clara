package io.github.arthursouto.claraapi.customers.domain.model;

/** A registered customer and the phone written for them. */
public record Contact(long customer, String phone) {
}
