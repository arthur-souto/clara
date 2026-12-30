package io.github.arthursouto.claraapi.customers.application.usecase;

import io.github.arthursouto.claraapi.identity.application.usecase.Administrators;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.application.port.in.ManageCustomersUseCase;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerAdministration;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerSpreadsheet;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException.Problem;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerData;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerImportResult;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerRow;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class CustomerAdministrationService implements ManageCustomersUseCase {

    static final int MAX_ROWS = 2000;

    private final UserRepository users;
    private final CustomerAdministration customers;
    private final CustomerSpreadsheet spreadsheet;
    private final TransactionRunner transaction;

    public CustomerAdministrationService(
            UserRepository users,
            CustomerAdministration customers,
            CustomerSpreadsheet spreadsheet,
            TransactionRunner transaction) {
        this.users = users;
        this.customers = customers;
        this.spreadsheet = spreadsheet;
        this.transaction = transaction;
    }

    @Override
    public PageResult<CustomerAccount> list(
            UUID actor, String text, boolean onlyMessaged, boolean onlyTest, PageQuery page) {
        Administrators.require(users, actor);
        return customers.search(text == null ? "" : text.strip(), onlyMessaged, onlyTest, page);
    }

    @Override
    public CustomerAccount create(UUID actor, CustomerData data) {
        Administrators.require(users, actor);
        CustomerData clean = valid(data);
        return transaction.execute(() -> {
            requireFree(clean.phone(), null);
            return customer(customers.insert(clean));
        });
    }

    @Override
    public CustomerAccount update(UUID actor, long id, CustomerData data) {
        Administrators.require(users, actor);
        CustomerData clean = valid(data);
        return transaction.execute(() -> {
            customer(id);
            requireFree(clean.phone(), id);
            customers.update(id, clean);
            return customer(id);
        });
    }

    @Override
    public void delete(UUID actor, long id) {
        Administrators.require(users, actor);
        transaction.execute(() -> {
            customer(id);
            customers.delete(id);
            return id;
        });
    }

    @Override
    public byte[] export(UUID actor) {
        Administrators.require(users, actor);
        return spreadsheet.write(customers.list());
    }

    /** All or nothing. The phone says who is who: new ones are created, known ones updated, nothing is deleted. */
    @Override
    public CustomerImportResult importFile(UUID actor, byte[] file) {
        Administrators.require(users, actor);
        List<CustomerRow> rows = spreadsheet.read(file);
        if (rows.size() > MAX_ROWS) {
            throw new ImportRejectedException(0, "TOO_MANY_ROWS");
        }
        List<Problem> problems = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<CustomerData> accepted = new ArrayList<>();
        for (CustomerRow row : rows) {
            CustomerData data = normalize(row.data());
            String problem = problem(data);
            if (problem == null && !seen.add(data.phone())) {
                problem = "DUPLICATE_PHONE";
            }
            if (problem != null) {
                problems.add(new Problem(row.line(), problem));
            }
            accepted.add(data);
        }
        if (!problems.isEmpty()) {
            throw new ImportRejectedException(problems);
        }
        return transaction.execute(() -> {
            int created = 0;
            for (CustomerData data : accepted) {
                Optional<CustomerAccount> existing = customers.findByPhone(data.phone());
                if (existing.isPresent()) {
                    customers.update(existing.get().id(), data);
                } else {
                    customers.insert(data);
                    created++;
                }
            }
            return new CustomerImportResult(created, accepted.size() - created);
        });
    }

    private void requireFree(String phone, Long owner) {
        boolean taken = customers.findByPhone(phone)
                .filter(found -> owner == null || found.id() != owner)
                .isPresent();
        if (taken) {
            throw new ConflictException("This phone is already in use");
        }
    }

    private CustomerAccount customer(long id) {
        return customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    private static CustomerData valid(CustomerData data) {
        CustomerData clean = normalize(data);
        String problem = problem(clean);
        if (problem != null) {
            throw new BusinessRuleException(problem);
        }
        return clean;
    }

    private static CustomerData normalize(CustomerData data) {
        return new CustomerData(data.name().strip(), data.phone().strip(), data.address().strip(),
                data.testCustomer(), data.doNotContact());
    }

    /** The same limits as the registration of an installation. */
    private static String problem(CustomerData data) {
        if (data.name().isEmpty() || data.name().length() > 120) {
            return "INVALID_NAME";
        }
        if (data.phone().isEmpty() || data.phone().length() > 20) {
            return "INVALID_PHONE";
        }
        if (data.address().isEmpty() || data.address().length() > 255) {
            return "INVALID_ADDRESS";
        }
        return null;
    }
}
