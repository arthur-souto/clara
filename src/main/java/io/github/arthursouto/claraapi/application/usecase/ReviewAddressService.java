package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.ReviewAddressUseCase;
import io.github.arthursouto.claraapi.application.port.out.AddressReviews;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.domain.exceptions.ResourceNotFoundException;
import java.util.UUID;

public class ReviewAddressService implements ReviewAddressUseCase {

    private final AddressReviews reviews;
    private final TransactionRunner transaction;
    private final UserRepository users;

    public ReviewAddressService(AddressReviews reviews, TransactionRunner transaction, UserRepository users) {
        this.reviews = reviews;
        this.transaction = transaction;
        this.users = users;
    }

    @Override
    public void review(UUID actor, long appointment, boolean useNew) {
        Administrators.require(users, actor);
        if (!transaction.execute(() -> reviews.review(appointment, useNew))) {
            throw new ResourceNotFoundException("This appointment has no address to check");
        }
    }
}
