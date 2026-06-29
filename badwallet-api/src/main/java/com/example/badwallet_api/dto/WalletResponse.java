package com.example.badwallet_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WalletResponse {
    private Long id;
    private String phoneNumber;
    private String email;
    private BigDecimal balance;
    private BigDecimal initialBalance;
    private String code;
    private String currency;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
