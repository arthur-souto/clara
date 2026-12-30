package io.github.arthursouto.claraapi.shared.domain.model;

import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;

/** Which page of a list is wanted; the first is 0. No list is ever read whole on behalf of a screen. */
public record PageQuery(int page, int size) {

    public static final int MAX_SIZE = 100;

    public PageQuery {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new BusinessRuleException("The page must not be negative and its size must be 1 to " + MAX_SIZE);
        }
    }

    public long offset() {
        return (long) page * size;
    }
}
