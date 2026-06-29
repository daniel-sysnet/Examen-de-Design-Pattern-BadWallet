package com.example.badwallet_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FacturePaymentRequest {
    private String phoneNumber;
    private String serviceName;
    private List<String> factureReferences;
}
