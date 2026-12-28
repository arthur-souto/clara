package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.CustomerDirectory;
import io.github.arthursouto.claraapi.domain.model.CustomerSuggestion;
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
    public List<CustomerSuggestion> findByName(String text, int limit) {
        // strpos takes the text literally, so % and _ are not wildcards.
        return jdbc.sql("""
                        select nome, telefone, endereco from cliente
                         where strpos(translate(lower(nome), :accented, :plain),
                                      translate(lower(:text), :accented, :plain)) > 0
                         order by nome, id
                         limit :limit""")
                .param("accented", ACCENTED)
                .param("plain", PLAIN)
                .param("text", text)
                .param("limit", limit)
                .query((row, number) -> new CustomerSuggestion(
                        row.getString("nome"), row.getString("telefone"), row.getString("endereco")))
                .list();
    }
}
