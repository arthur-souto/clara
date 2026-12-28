package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.domain.model.CustomerData;
import io.github.arthursouto.claraapi.domain.model.CustomerImportResult;
import java.util.List;
import java.util.UUID;

/** Every method takes who is asking, and refuses anyone who is not an active administrator. */
public interface ManageCustomersUseCase {

    List<CustomerAccount> list(UUID actor);

    CustomerAccount create(UUID actor, CustomerData data);

    CustomerAccount update(UUID actor, long id, CustomerData data);

    /** Removes the customer with their appointments, answers and history. */
    void delete(UUID actor, long id);

    byte[] export(UUID actor);

    CustomerImportResult importFile(UUID actor, byte[] file);
}
