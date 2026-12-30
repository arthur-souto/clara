package io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence;

import java.sql.Types;
import io.github.arthursouto.claraapi.customers.application.port.out.AddressReviews;
import org.springframework.jdbc.core.simple.JdbcClient;

public class JdbcAddressReviews implements AddressReviews {

    private final JdbcClient jdbc;

    public JdbcAddressReviews(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private record Pending(long customer, String address, Double latitude, Double longitude, String landmark) {
    }

    @Override
    public boolean review(long appointment, boolean useNew) {
        Pending pending = jdbc.sql("""
                select c.id, i.endereco_informado, c.latitude, c.longitude, c.ponto_referencia
                  from instalacao i join cliente c on c.id = i.cliente_id
                 where i.id = :appointment and i.endereco_confirmado is false
                   for update""")
                .param("appointment", appointment)
                .query((row, number) -> new Pending(
                        row.getLong(1),
                        row.getString(2),
                        row.getObject(3, Double.class),
                        row.getObject(4, Double.class),
                        row.getString(5)))
                .optional()
                .orElse(null);
        if (pending == null || (useNew && pending.address() == null)) {
            return false;
        }
        if (useNew) {
            jdbc.sql("update cliente set endereco = :address where id = :customer")
                    .param("address", pending.address())
                    .param("customer", pending.customer())
                    .update();
        }
        // What the customer sent after saying "no" is about the new address: it stays only with that one.
        // A second statement, because changing the address clears the location.
        jdbc.sql("""
                update cliente set latitude = :latitude, longitude = :longitude, ponto_referencia = :landmark
                 where id = :customer""")
                .param("latitude", useNew ? pending.latitude() : null, Types.DOUBLE)
                .param("longitude", useNew ? pending.longitude() : null, Types.DOUBLE)
                .param("landmark", useNew ? pending.landmark() : null, Types.VARCHAR)
                .param("customer", pending.customer())
                .update();
        jdbc.sql("update instalacao set endereco_confirmado = true where id = :appointment")
                .param("appointment", appointment)
                .update();
        return true;
    }
}
