package com.example.payment_service.service;

import com.example.payment_service.dto.FactureResponse;
import com.example.payment_service.dto.FacturesListResponse;
import com.example.payment_service.entity.Facture;
import com.example.payment_service.repository.FactureRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FactureService {

    @Autowired
    private FactureRepository factureRepository;

    private static final String[] UNITES = {"ISM", "WOYAFAL", "SENELEC", "SENCODI"};

    /**
     * 2.2 Consulter les factures impayées du mois en cours
     */
    public FacturesListResponse getCurrentMonthFactures(String walletCode) {
        List<Facture> factures = factureRepository.findCurrentMonthUnpaidFactures(walletCode);
        return buildFacturesResponse(walletCode, factures);
    }

    /**
     * 2.3 Consulter les factures impayées du mois en cours filtrées par unité de paiement
     */
    public FacturesListResponse getCurrentMonthFacturesByUnite(String walletCode, String unite) {
        List<Facture> factures = factureRepository.findCurrentMonthUnpaidFacturesByUnite(walletCode, unite);
        return buildFacturesResponse(walletCode, factures);
    }

    /**
     * 2.4 Consulter les factures impayées sur une période
     */
    public FacturesListResponse getFacturesByPeriod(String walletCode, LocalDate debut, LocalDate fin) {
        List<Facture> factures = factureRepository.findUnpaidFacturesByPeriod(walletCode, debut, fin);
        return buildFacturesResponse(walletCode, factures);
    }

    /**
     * Récupérer une facture précise par sa référence.
     * Utilisé par badwallet-api (PaymentServiceClient) pour connaître le VRAI montant
     * à débiter lors d'un paiement de factures spécifiques (1.10).
     */
    public FactureResponse getByReference(String reference) {
        Facture facture = factureRepository.findByReference(reference)
                .orElseThrow(() -> new RuntimeException("Facture non trouvée: " + reference));
        return convertToResponse(facture);
    }

    /**
     * Marquer une facture comme payée (appelé après un paiement réussi côté badwallet-api).
     */
    @Transactional
    public FactureResponse markAsPaid(String reference) {
        Facture facture = factureRepository.findByReference(reference)
                .orElseThrow(() -> new RuntimeException("Facture non trouvée: " + reference));
        facture.setStatut(Facture.StatutFacture.PAYEE);
        Facture saved = factureRepository.save(facture);
        return convertToResponse(saved);
    }

    /**
     * Génère des factures d'exemple pour un portefeuille donné.
     * Reprend la logique qui vivait avant dans WalletService.createSampleFactures(),
     * désormais déclenchée par badwallet-api via PaymentServiceClient lors du seeding (1.1).
     */
    @Transactional
    public void seedSampleFactures(String walletCode) {
        LocalDate today = LocalDate.now();

        for (int i = 0; i < 5; i++) {
            Facture facture = new Facture();
            facture.setWalletCode(walletCode);
            facture.setReference("FAC-" + UNITES[i % 4] + "-" + walletCode + "-" + (i + 1));
            facture.setUnite(UNITES[i % 4]);
            facture.setMontant(new BigDecimal(3000 + i * 1000));
            facture.setDateFacture(today);
            facture.setDateEchance(today.plusDays(30));
            facture.setStatut(Facture.StatutFacture.IMPAYEE);
            facture.setDescription("Facture " + UNITES[i % 4] + " du mois en cours");

            factureRepository.save(facture);
        }
    }

    /**
     * Construire la réponse avec liste de factures et totaux
     */
    private FacturesListResponse buildFacturesResponse(String walletCode, List<Facture> factures) {
        List<FactureResponse> factureResponses = factures.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        BigDecimal totalMontant = factures.stream()
                .map(Facture::getMontant)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        FacturesListResponse response = new FacturesListResponse();
        response.setWalletCode(walletCode);
        response.setFactures(factureResponses);
        response.setTotalMontant(totalMontant);
        response.setNombreFactures(factures.size());

        return response;
    }

    /**
     * Convertir une entité Facture en DTO FactureResponse
     */
    private FactureResponse convertToResponse(Facture facture) {
        return new FactureResponse(
                facture.getId(),
                facture.getReference(),
                facture.getUnite(),
                facture.getMontant(),
                facture.getDateFacture(),
                facture.getDateEchance(),
                facture.getStatut().toString(),
                facture.getDescription()
        );
    }
}
