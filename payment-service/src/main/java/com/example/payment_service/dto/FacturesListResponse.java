package com.example.payment_service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FacturesListResponse {
    private String walletCode;
    private List<FactureResponse> factures;
    private BigDecimal totalMontant;
    private Integer nombreFactures;
}
