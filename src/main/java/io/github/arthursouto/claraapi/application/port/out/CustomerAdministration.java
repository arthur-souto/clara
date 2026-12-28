package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.domain.model.CustomerData;
import java.util.List;
import java.util.Optional;

public interface CustomerAdministration {

    List<CustomerAccount> list();

    Optional<CustomerAccount> findById(long id);

    Optional<CustomerAccount> findByPhone(String phone);

    long insert(CustomerData data);

    void update(long id, CustomerData data);

    /** Everything that belongs to the customer goes too. */
    void delete(long id);
}
