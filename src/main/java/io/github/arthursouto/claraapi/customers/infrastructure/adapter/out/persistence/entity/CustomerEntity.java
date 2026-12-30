package io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cliente")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false)
    private String name;

    @Column(name = "telefone", nullable = false)
    private String phone;

    @Column(name = "endereco", nullable = false)
    private String address;

    @Column(name = "chat_id")
    private Long chatId;

    /** Only read here; recognizing the phone writes it. */
    @Column(name = "whatsapp_id", insertable = false, updatable = false)
    private String whatsappId;

    /** Only read here; the customer administration writes it. */
    @Column(name = "nao_contatar", insertable = false, updatable = false)
    private boolean doNotContact;

    public CustomerEntity(String name, String phone, String address) {
        this.name = name;
        this.phone = phone;
        this.address = address;
    }
}
