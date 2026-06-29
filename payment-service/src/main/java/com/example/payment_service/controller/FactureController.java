package com.example.payment_service.controller;

import com.example.payment_service.dto.FactureResponse;
import com.example.payment_service.dto.FacturesListResponse;
import com.example.payment_service.dto.SeedFacturesRequest;
import com.example.payment_service.service.FactureService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

/**
 * Routes internes de payment-service (port 8081), consommées par badwallet-api
 * via PaymentServiceClient. Ce sont ces routes que ProxyController (côté badwallet-api)
 * relaie pour la Partie 2 du sujet (/api/external/factures/**).
 */
@RestController
@RequestMapping("/api/factures")
public class FactureController {

    @Autowired
    private FactureService factureService;

    /**
     * Équivalent interne de 2.2 / 2.3 : factures impayées du mois en cours,
     * avec filtre optionnel par unité (ISM, WOYAFAL, ...).
     */
    @GetMapping("/{code}/current")
    public ResponseEntity<?> getCurrentFactures(
            @PathVariable String code,
            @RequestParam(required = false) String unite) {
        try {
            FacturesListResponse response = (unite != null && !unite.isEmpty())
                    ? factureService.getCurrentMonthFacturesByUnite(code, unite)
                    : factureService.getCurrentMonthFactures(code);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * Équivalent interne de 2.4 : factures impayées sur une période donnée.
     */
    @GetMapping("/{code}/periode")
    public ResponseEntity<?> getFacturesByPeriod(
            @PathVariable String code,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        try {
            FacturesListResponse response = factureService.getFacturesByPeriod(code, debut, fin);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * Récupérer une facture précise par référence (ex: FAC-ISM-3-1).
     * Utilisé par badwallet-api pour connaître le vrai montant à débiter (1.10 pay-factures).
     */
    @GetMapping("/reference/{reference}")
    public ResponseEntity<?> getByReference(@PathVariable String reference) {
        try {
            FactureResponse response = factureService.getByReference(reference);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * Marquer une facture comme payée. Appelé par badwallet-api après un débit réussi.
     */
    @PostMapping("/reference/{reference}/pay")
    public ResponseEntity<?> markAsPaid(@PathVariable String reference) {
        try {
            FactureResponse response = factureService.markAsPaid(reference);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * Génère des factures d'exemple pour un wallet donné.
     * Appelé par badwallet-api lors du seeding global (1.1 POST /api/wallets/seed).
     */
    @PostMapping("/seed")
    public ResponseEntity<String> seedFactures(@RequestBody SeedFacturesRequest request) {
        try {
            factureService.seedSampleFactures(request.getWalletCode());
            return ResponseEntity.ok("Factures seedées pour " + request.getWalletCode());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Erreur: " + e.getMessage());
        }
    }
}
