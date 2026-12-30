package io.github.arthursouto.claraapi.shared.domain.model;

import java.util.List;

/** The items of one page and how many there are in all of them. */
public record PageResult<T>(List<T> items, long total, int page, int size) {

    public static <T> PageResult<T> of(List<T> items, long total, PageQuery query) {
        return new PageResult<>(items, total, query.page(), query.size());
    }
}
