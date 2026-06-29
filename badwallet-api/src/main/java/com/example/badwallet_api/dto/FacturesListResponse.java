package com.example.badwallet_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

/**
 * Miroir du FacturesListResponse de payment-service, côté badwallet-api.
 * Utilisé pour désérialiser les réponses JSON reçues via PaymentServiceClient.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FacturesListResponse {
    private String walletCode;
    private List<FactureResponse> factures;
    private BigDecimal totalMontant;
    private Integer nombreFactures;
}
