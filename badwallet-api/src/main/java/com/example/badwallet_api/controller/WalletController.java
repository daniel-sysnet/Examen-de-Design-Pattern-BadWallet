package com.example.badwallet_api.controller;

import com.example.badwallet_api.dto.*;
import com.example.badwallet_api.service.WalletService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/wallets")
@CrossOrigin(origins = "*")
public class WalletController {

    @Autowired
    private WalletService walletService;

    /**
     * 1.1 Seeder la base de données badwallet-api
     */
    @PostMapping("/seed")
    public ResponseEntity<String> seedDatabase(
            @RequestParam(defaultValue = "10") int numWallets,
            @RequestParam(defaultValue = "100") int eventsPerWallet) {
        try {
            walletService.seedDatabase(numWallets, eventsPerWallet);
            return ResponseEntity.ok("Base de données seedée avec succès");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Erreur lors du seeding: " + e.getMessage());
        }
    }

    /**
     * 1.2 Créer un nouveau portefeuille
     */
    @PostMapping
    public ResponseEntity<?> createWallet(@RequestBody CreateWalletRequest request) {
        try {
            WalletResponse wallet = walletService.createWallet(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(wallet);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * 1.3 Lister tous les portefeuilles (Paginé)
     */
    @GetMapping
    public ResponseEntity<Page<WalletResponse>> listWallets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<WalletResponse> wallets = walletService.listWallets(pageable);
            return ResponseEntity.ok(wallets);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 1.4 Consulter un portefeuille par numéro de téléphone
     */
    @GetMapping("/{phoneNumber}")
    public ResponseEntity<?> getWalletByPhoneNumber(@PathVariable String phoneNumber) {
        try {
            WalletResponse wallet = walletService.getWalletByPhoneNumber(phoneNumber);
            return ResponseEntity.ok(wallet);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Portefeuille non trouvé");
        }
    }

    /**
     * 1.5 Consulter uniquement le solde à jour
     */
    @GetMapping("/{phoneNumber}/balance")
    public ResponseEntity<?> getBalance(@PathVariable String phoneNumber) {
        try {
            BigDecimal balance = walletService.getBalance(phoneNumber);
            return ResponseEntity.ok(balance);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Portefeuille non trouvé");
        }
    }

    /**
     * 1.6 Effectuer un Dépôt (CREDIT_CARD, WALLET_TARGET)
     */
    @PostMapping("/{id}/deposit")
    public ResponseEntity<?> deposit(@PathVariable Long id, @RequestBody DepositRequest request) {
        try {
            TransactionResponse transaction = walletService.deposit(id, request);
            return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * 1.7 Effectuer un Retrait (frais de 1% du montant plafonnés à 5000 CFA)
     */
    @PostMapping("/withdraw")
    public ResponseEntity<?> withdraw(@RequestBody WithdrawRequest request) {
        try {
            TransactionResponse transaction = walletService.withdraw(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * 1.8 Effectuer un Transfert entre deux portefeuilles
     */
    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(@RequestBody TransferRequest request) {
        try {
            TransactionResponse transaction = walletService.transfer(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * 1.9 Payer une facture du mois en cours (ISM, WOYAFAL) via payment-service
     */
    @PostMapping("/pay")
    public ResponseEntity<?> pay(@RequestBody PaymentRequest request) {
        try {
            TransactionResponse transaction = walletService.pay(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * 1.10 Payer des factures spécifiques
     */
    @PostMapping("/pay-factures")
    public ResponseEntity<?> payFactures(@RequestBody FacturePaymentRequest request) {
        try {
            TransactionResponse transaction = walletService.payFactures(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Erreur: " + e.getMessage());
        }
    }

    /**
     * 1.11 Consulter l'historique des transactions par téléphone
     */
    @GetMapping("/{phoneNumber}/transactions")
    public ResponseEntity<?> getTransactionHistory(@PathVariable String phoneNumber) {
        try {
            List<TransactionResponse> transactions = walletService.getTransactionHistory(phoneNumber);
            return ResponseEntity.ok(transactions);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Portefeuille non trouvé");
        }
    }
}
