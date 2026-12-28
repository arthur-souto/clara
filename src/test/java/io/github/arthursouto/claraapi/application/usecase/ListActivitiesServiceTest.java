package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ListActivitiesServiceTest {

    private final ListActivitiesService service = new ListActivitiesService(limit -> List.of());

    @Test
    void acceptsALimitInRange() {
        assertThat(service.recent(ListActivitiesService.MAX_LIMIT)).isEmpty();
    }

    @Test
    void rejectsALimitOutOfRange() {
        assertThatThrownBy(() -> service.recent(0)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.recent(101)).isInstanceOf(BusinessRuleException.class);
    }
}
