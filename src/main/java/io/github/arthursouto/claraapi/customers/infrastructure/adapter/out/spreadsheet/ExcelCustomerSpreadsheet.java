package io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.spreadsheet;

import io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.spreadsheet.Sheets;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerSpreadsheet;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException.Problem;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerData;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerRow;
import java.util.ArrayList;
import java.util.List;

/** One sheet of customers. The exported file, once edited, is what the import reads. */
public class ExcelCustomerSpreadsheet implements CustomerSpreadsheet {

    private static final String NAME = "Nome";
    private static final String PHONE = "Telefone";
    private static final String ADDRESS = "Endereço";
    private static final String TEST = "Teste";
    private static final String BLOCKED = "Não contatar";
    /** Exported for information; the import does not read them. */
    private static final String MESSAGED = "Recebeu mensagem";
    private static final String INSTALLATIONS = "Instalações";
    private static final List<String> HEADERS = List.of(NAME, PHONE, ADDRESS, TEST, BLOCKED);

    @Override
    public byte[] write(List<CustomerAccount> customers) {
        List<String> headers = new ArrayList<>(HEADERS);
        headers.add(MESSAGED);
        headers.add(INSTALLATIONS);
        return Sheets.write("Clientes", headers, customers.stream()
                .map(customer -> List.of(customer.name(), customer.phone(), customer.address(),
                        Sheets.answer(customer.testCustomer()), Sheets.answer(customer.doNotContact()),
                        Sheets.answer(customer.messaged()), String.valueOf(customer.installations())))
                .toList());
    }

    @Override
    public List<CustomerRow> read(byte[] file) {
        List<CustomerRow> rows = new ArrayList<>();
        List<Problem> problems = new ArrayList<>();
        for (Sheets.Line line : Sheets.read(file, HEADERS, List.of(NAME, PHONE, ADDRESS))) {
            Boolean test = Sheets.flag(line.value().apply(TEST), false);
            Boolean blocked = Sheets.flag(line.value().apply(BLOCKED), false);
            if (test == null || blocked == null) {
                problems.add(new Problem(line.number(), "INVALID_FLAG"));
                continue;
            }
            rows.add(new CustomerRow(line.number(), new CustomerData(line.value().apply(NAME),
                    line.value().apply(PHONE), line.value().apply(ADDRESS), test, blocked)));
        }
        if (!problems.isEmpty()) {
            throw new ImportRejectedException(problems);
        }
        return rows;
    }
}
