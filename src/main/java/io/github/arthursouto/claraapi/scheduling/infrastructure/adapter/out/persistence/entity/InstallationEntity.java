package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.entity;

import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.entity.CustomerEntity;
import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "instalacao")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InstallationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private CustomerEntity customer;

    @Column(name = "codigo_convite", nullable = false)
    private String inviteCode;

    @Column(name = "data", nullable = false)
    private LocalDate date;

    @Column(name = "turno", nullable = false)
    private String shift;

    @Column(name = "status", nullable = false)
    private String status = "PENDENTE";

    @Column(name = "etapa", nullable = false)
    private String step = "NAO_INICIADA";

    @Column(name = "novo_dia")
    private LocalDate newDate;

    @Column(name = "novo_turno")
    private String newShift;

    @Column(name = "reagendada_de")
    private Long rescheduledFrom;

    @Column(name = "interagida_em")
    private Instant interactedAt;

    public InstallationEntity(CustomerEntity customer, String inviteCode, LocalDate date, String shift) {
        this.customer = customer;
        this.inviteCode = inviteCode;
        this.date = date;
        this.shift = shift;
    }

    public InstallationEntity(
            CustomerEntity customer, String inviteCode, LocalDate date, String shift, Long rescheduledFrom) {
        this(customer, inviteCode, date, shift);
        this.rescheduledFrom = rescheduledFrom;
    }
}
