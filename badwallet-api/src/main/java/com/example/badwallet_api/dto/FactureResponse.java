package com.example.badwallet_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Miroir du FactureResponse de payment-service, côté badwallet-api.
 * Utilisé pour désérialiser les réponses JSON reçues via PaymentServiceClient.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FactureResponse {
    private Long id;
    private String reference;
    private String unite;
    private BigDecimal montant;
    private LocalDate dateFacture;
    private LocalDate dateEchance;
    private String statut;
    private String description;
}
