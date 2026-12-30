package io.github.arthursouto.claraapi.customers.application.usecase;

import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import org.junit.jupiter.api.Test;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerDirectory;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SearchCustomersServiceTest {

    private static final PageQuery PAGE = new PageQuery(0, 8);

    private final CustomerDirectory customers = mock(CustomerDirectory.class);
    private final SearchCustomersService service = new SearchCustomersService(customers);

    @Test
    void doesNotSearchForASingleLetter() {
        assertThat(service.search(" a ", PAGE).items()).isEmpty();
        verifyNoInteractions(customers);
    }

    @Test
    void searchesTheTrimmedTextWithALimit() {
        service.search("  ana ", PAGE);

        verify(customers).findByName("ana", PAGE);
    }
}
