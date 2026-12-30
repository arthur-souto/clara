package io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence;

import java.util.Map;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerDirectory;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerSuggestion;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.util.List;

public class JdbcCustomerDirectory implements CustomerDirectory {

    private static final String ACCENTED = "áàâãäéèêëíìîïóòôõöúùûüçñ";
    private static final String PLAIN = "aaaaaeeeeiiiiooooouuuucn";

    private final JdbcClient jdbc;

    public JdbcCustomerDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<CustomerSuggestion> findByName(String text, PageQuery page) {
        // strpos takes the text literally, so % and _ are not wildcards.
        String where = """
                 from cliente
                where strpos(translate(lower(nome), :accented, :plain),
                             translate(lower(:text), :accented, :plain)) > 0""";
        Map<String, Object> params = Map.of("accented", ACCENTED, "plain", PLAIN, "text", text,
                "size", page.size(), "offset", page.offset());
        long total = jdbc.sql("select count(*)" + where).params(params).query(Long.class).single();
        List<CustomerSuggestion> items = jdbc
                .sql("select nome, telefone, endereco" + where + " order by nome, id limit :size offset :offset")
                .params(params)
                .query((row, number) -> new CustomerSuggestion(
                        row.getString("nome"), row.getString("telefone"), row.getString("endereco")))
                .list();
        return PageResult.of(items, total, page);
    }
}
