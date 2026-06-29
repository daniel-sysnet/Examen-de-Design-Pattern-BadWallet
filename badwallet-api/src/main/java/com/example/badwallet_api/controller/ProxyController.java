package com.example.badwallet_api.controller;

import com.example.badwallet_api.client.PaymentServiceClient;
import com.example.badwallet_api.dto.FacturesListResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

/**
 * Partie 2 du sujet : Proxy API dans badwallet-api.
 * Ce contrôleur ne contient plus de logique métier sur les factures : il relaie
 * la requête vers payment-service (port 8081) via PaymentServiceClient, et
 * retourne la réponse telle que reçue. C'est un vrai proxy.
 */
@RestController
@RequestMapping("/api/external/factures")
@CrossOrigin(origins = "*")
public class ProxyController {

    @Autowired
    private PaymentServiceClient paymentServiceClient;

    /**
     * 2.2 & 2.3 Consulter les factures impayées du mois en cours (avec filtrage optionnel par unité)
     */
    @GetMapping("/{code}/current")
    public ResponseEntity<?> getCurrentFactures(
            @PathVariable String code,
            @RequestParam(required = false) String unite) {
        try {
            FacturesListResponse response = paymentServiceClient.getCurrentFactures(code, unite);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(404).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * 2.4 Consulter les factures impayées sur une période
     */
    @GetMapping("/{code}/periode")
    public ResponseEntity<?> getFacturesByPeriod(
            @PathVariable String code,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        try {
            FacturesListResponse response = paymentServiceClient.getFacturesByPeriod(code, debut, fin);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(404).body("Erreur: " + e.getMessage());
        }
    }
}
