package io.github.arthursouto.claraapi.customers.application.port.out;

import io.github.arthursouto.claraapi.customers.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerRow;
import java.util.List;

public interface CustomerSpreadsheet {

    byte[] write(List<CustomerAccount> customers);

    /** Fails with {@code ImportRejectedException} when the file cannot be understood. */
    List<CustomerRow> read(byte[] file);
}
