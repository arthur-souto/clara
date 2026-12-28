package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.PageResult;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.domain.model.CustomerData;
import java.util.List;
import java.util.Optional;

public interface CustomerAdministration {

    /** Every customer, for the spreadsheet. */
    List<CustomerAccount> list();

    PageResult<CustomerAccount> search(String text, boolean onlyMessaged, boolean onlyTest, PageQuery page);

    Optional<CustomerAccount> findById(long id);

    Optional<CustomerAccount> findByPhone(String phone);

    long insert(CustomerData data);

    void update(long id, CustomerData data);

    /** Everything that belongs to the customer goes too. */
    void delete(long id);
}
