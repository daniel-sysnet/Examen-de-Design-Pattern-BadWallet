package com.example.payment_service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Utilisé par badwallet-api pour demander à payment-service de générer
 * des factures d'exemple pour un portefeuille donné, lors du seeding (1.1).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SeedFacturesRequest {
    private String walletCode;
}
