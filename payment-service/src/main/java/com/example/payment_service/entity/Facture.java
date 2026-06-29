package com.example.payment_service.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "factures")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Facture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String walletCode;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(nullable = false)
    private String unite;

    @Column(nullable = false)
    private BigDecimal montant;

    @Column(name = "date_facture", nullable = false)
    private LocalDate dateFacture;

    @Column(name = "date_echance", nullable = false)
    private LocalDate dateEchance;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatutFacture statut;

    @Column(name = "description")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum StatutFacture {
        PAYEE, IMPAYEE, PARTIELLEMENT_PAYEE
    }
}
