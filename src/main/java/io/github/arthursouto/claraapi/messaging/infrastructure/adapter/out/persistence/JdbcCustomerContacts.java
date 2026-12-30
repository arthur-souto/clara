package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.messaging.application.port.out.CustomerContacts;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.customers.domain.model.Contact;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

public class JdbcCustomerContacts implements CustomerContacts {

    private final JdbcClient jdbc;

    public JdbcCustomerContacts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean isLinked(ChatId chatId) {
        return jdbc.sql("select count(*) from cliente where whatsapp_id = ?")
                .param(Long.toString(chatId.value()))
                .query(Long.class)
                .single() > 0;
    }

    @Override
    public List<Contact> withPhoneEnding(String digits) {
        return jdbc.sql("""
                select id, telefone from cliente where regexp_replace(telefone, '[^0-9]', '', 'g') like '%' || ?""")
                .param(digits)
                .query((row, number) -> new Contact(row.getLong("id"), row.getString("telefone")))
                .list();
    }

    @Override
    public void link(long customer, ChatId chatId) {
        jdbc.sql("update cliente set whatsapp_id = ? where id = ?")
                .params(Long.toString(chatId.value()), customer)
                .update();
    }
}
