package io.github.arthursouto.claraapi.application.usecase;

import org.junit.jupiter.api.Test;
import io.github.arthursouto.claraapi.application.port.out.CustomerDirectory;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SearchCustomersServiceTest {

    private final CustomerDirectory customers = mock(CustomerDirectory.class);
    private final SearchCustomersService service = new SearchCustomersService(customers);

    @Test
    void doesNotSearchForASingleLetter() {
        assertThat(service.search(" a ")).isEmpty();
        verifyNoInteractions(customers);
    }

    @Test
    void searchesTheTrimmedTextWithALimit() {
        service.search("  ana ");

        verify(customers).findByName("ana", SearchCustomersService.LIMIT);
    }
}
