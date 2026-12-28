package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.PageResult;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.domain.model.CustomerData;
import io.github.arthursouto.claraapi.domain.model.CustomerImportResult;
import java.util.UUID;

/** Every method takes who is asking, and refuses anyone who is not an active administrator. */
public interface ManageCustomersUseCase {

    /** By name, phone or address; a blank text means all. */
    PageResult<CustomerAccount> list(
            UUID actor, String text, boolean onlyMessaged, boolean onlyTest, PageQuery page);

    CustomerAccount create(UUID actor, CustomerData data);

    CustomerAccount update(UUID actor, long id, CustomerData data);

    /** Removes the customer with their appointments, answers and history. */
    void delete(UUID actor, long id);

    byte[] export(UUID actor);

    CustomerImportResult importFile(UUID actor, byte[] file);
}
