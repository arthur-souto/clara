package io.github.arthursouto.claraapi.customers.domain.model;

import java.time.Instant;

/**
 * A customer as an administrator sees it. {@code messaged} means the bot already talks to them;
 * {@code lastMessageAt} is the latest movement of their appointments.
 */
public record CustomerAccount(
        long id,
        String name,
        String phone,
        String address,
        boolean testCustomer,
        boolean doNotContact,
        boolean messaged,
        Instant lastMessageAt,
        int installations) {
}
