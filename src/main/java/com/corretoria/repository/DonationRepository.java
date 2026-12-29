package com.corretoria.repository;

import com.corretoria.entity.Donation;
import com.corretoria.entity.SupporterTotal;
import com.corretoria.enums.DonationStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acesso ao agregado raiz {@link Donation} e às somas que formam a página de apoiadores. */
public interface DonationRepository extends JpaRepository<Donation, Long> {

    Page<Donation> findByDonorId(Long donorId, Pageable pageable);

    Page<Donation> findByStatus(DonationStatus status, Pageable pageable);

    /** Ver {@code ListingRepository.findRealtorIdById}: projeção para a checagem de posse. */
    @Query("SELECT d.donor.id FROM Donation d WHERE d.id = :id")
    Optional<Long> findDonorIdById(@Param("id") Long id);

    /**
     * Ranking de apoiadores: quem somou mais primeiro e, no empate, quem chegou ao valor antes.
     *
     * <p>Só entra doação confirmada de quem aceitou aparecer. O agrupamento é por id, e não por
     * nome, para que duas pessoas homônimas não virem uma só.
     *
     * <p>O início do período é sempre informado, mesmo para "desde sempre": um critério nulo
     * obrigaria a consulta a tratar dois casos.
     */
    @Query(value = """
            SELECT new com.corretoria.entity.SupporterTotal(
                u.name, SUM(d.amount), COUNT(d), MAX(d.confirmedAt))
            FROM Donation d JOIN d.donor u
            WHERE d.status = com.corretoria.enums.DonationStatus.CONFIRMED
              AND d.publiclyVisible = true
              AND d.confirmedAt >= :since
            GROUP BY u.id, u.name
            ORDER BY SUM(d.amount) DESC, MAX(d.confirmedAt) ASC, u.id ASC
            """,
            countQuery = """
            SELECT COUNT(DISTINCT d.donor.id) FROM Donation d
            WHERE d.status = com.corretoria.enums.DonationStatus.CONFIRMED
              AND d.publiclyVisible = true
              AND d.confirmedAt >= :since
            """)
    Page<SupporterTotal> findSupportersSince(
            @Param("since") LocalDateTime since, Pageable pageable);

    /** Total recebido no período, contando também quem preferiu não aparecer. */
    @Query("""
            SELECT COALESCE(SUM(d.amount), 0) FROM Donation d
            WHERE d.status = com.corretoria.enums.DonationStatus.CONFIRMED
              AND d.confirmedAt >= :since
            """)
    BigDecimal sumConfirmedSince(@Param("since") LocalDateTime since);

    /** Quantas pessoas doaram no período, contando também quem preferiu não aparecer. */
    @Query("""
            SELECT COUNT(DISTINCT d.donor.id) FROM Donation d
            WHERE d.status = com.corretoria.enums.DonationStatus.CONFIRMED
              AND d.confirmedAt >= :since
            """)
    long countDonorsSince(@Param("since") LocalDateTime since);
}
