package com.example.payment_service.repository;

import com.example.payment_service.entity.Facture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface FactureRepository extends JpaRepository<Facture, Long> {

    List<Facture> findByWalletCode(String walletCode);

    List<Facture> findByWalletCodeAndStatut(String walletCode, Facture.StatutFacture statut);

    List<Facture> findByWalletCodeAndUniteAndStatut(String walletCode, String unite, Facture.StatutFacture statut);

    Optional<Facture> findByReference(String reference);

    @Query("SELECT f FROM Facture f WHERE f.walletCode = :walletCode AND f.statut = 'IMPAYEE' " +
           "AND MONTH(f.dateFacture) = MONTH(CURRENT_DATE) AND YEAR(f.dateFacture) = YEAR(CURRENT_DATE)")
    List<Facture> findCurrentMonthUnpaidFactures(@Param("walletCode") String walletCode);

    @Query("SELECT f FROM Facture f WHERE f.walletCode = :walletCode AND f.statut = 'IMPAYEE' " +
           "AND MONTH(f.dateFacture) = MONTH(CURRENT_DATE) AND YEAR(f.dateFacture) = YEAR(CURRENT_DATE) " +
           "AND f.unite = :unite")
    List<Facture> findCurrentMonthUnpaidFacturesByUnite(@Param("walletCode") String walletCode, @Param("unite") String unite);

    @Query("SELECT f FROM Facture f WHERE f.walletCode = :walletCode AND f.statut = 'IMPAYEE' " +
           "AND f.dateFacture BETWEEN :debut AND :fin")
    List<Facture> findUnpaidFacturesByPeriod(@Param("walletCode") String walletCode,
                                              @Param("debut") LocalDate debut,
                                              @Param("fin") LocalDate fin);
}
