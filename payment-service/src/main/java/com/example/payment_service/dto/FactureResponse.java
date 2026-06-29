package com.example.payment_service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;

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
