package io.github.arthursouto.claraapi.shared.domain.model;

import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageQueryTest {

    @Test
    void skipsThePagesBefore() {
        assertThat(new PageQuery(3, 50).offset()).isEqualTo(150);
    }

    @Test
    void rejectsAPageOutOfRange() {
        assertThatThrownBy(() -> new PageQuery(-1, 10)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> new PageQuery(0, 0)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> new PageQuery(0, PageQuery.MAX_SIZE + 1)).isInstanceOf(BusinessRuleException.class);
    }
}
