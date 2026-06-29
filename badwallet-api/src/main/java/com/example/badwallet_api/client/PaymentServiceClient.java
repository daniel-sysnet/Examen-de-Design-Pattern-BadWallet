package com.example.badwallet_api.client;

import com.example.badwallet_api.dto.FactureResponse;
import com.example.badwallet_api.dto.FacturesListResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import java.time.LocalDate;

@Component
public class PaymentServiceClient {

    @Value("${payment.service.url:http://localhost:8081}")
    private String paymentServiceUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public FacturesListResponse getCurrentFactures(String walletCode, String unite) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(paymentServiceUrl + "/api/factures/" + walletCode + "/current");
        if (unite != null && !unite.isEmpty()) {
            builder.queryParam("unite", unite);
        }
        return restTemplate.getForObject(builder.toUriString(), FacturesListResponse.class);
    }

    public FacturesListResponse getFacturesByPeriod(String walletCode, LocalDate debut, LocalDate fin) {
        String url = UriComponentsBuilder
                .fromUriString(paymentServiceUrl + "/api/factures/" + walletCode + "/periode")
                .queryParam("debut", debut)
                .queryParam("fin", fin)
                .toUriString();
        return restTemplate.getForObject(url, FacturesListResponse.class);
    }

    public FactureResponse getFactureByReference(String reference) {
        String url = paymentServiceUrl + "/api/factures/reference/" + reference;
        return restTemplate.getForObject(url, FactureResponse.class);
    }

    public void markFactureAsPaid(String reference) {
        String url = paymentServiceUrl + "/api/factures/reference/" + reference + "/pay";
        restTemplate.postForObject(url, null, FactureResponse.class);
    }

    public void seedFacturesForWallet(String walletCode) {
        SeedFacturesRequestBody body = new SeedFacturesRequestBody(walletCode);
        String url = paymentServiceUrl + "/api/factures/seed";
        restTemplate.postForObject(url, body, String.class);
    }

    private record SeedFacturesRequestBody(String walletCode) {
    }
}