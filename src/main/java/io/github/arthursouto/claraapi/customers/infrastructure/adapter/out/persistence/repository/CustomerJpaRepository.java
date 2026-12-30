package io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.repository;

import java.util.Optional;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.entity.CustomerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, Long> {

    @Transactional
    @Modifying
    @Query("""
            update CustomerEntity c
               set c.chatId = :chatId
             where c.id = (select i.customer.id from InstallationEntity i where i.inviteCode = :code)
               and (c.chatId is null or c.chatId = :chatId)""")
    int linkChat(@Param("code") String code, @Param("chatId") long chatId);

    /** Two registrations of the same phone at once must not fail: the second one reuses the customer. */
    @Modifying
    @Query(value = """
            insert into cliente (nome, telefone, endereco) values (:name, :phone, :address)
            on conflict (telefone) do update set nome = excluded.nome, endereco = excluded.endereco""", nativeQuery = true)
    void insertOrUpdate(@Param("name") String name, @Param("phone") String phone, @Param("address") String address);

    @Query("select c from CustomerEntity c where c.phone = :phone")
    Optional<CustomerEntity> findByPhone(@Param("phone") String phone);
}
