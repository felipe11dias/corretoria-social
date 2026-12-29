package com.corretoria.repository;

import com.corretoria.entity.Proposal;
import com.corretoria.enums.ProposalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acesso ao agregado raiz {@link Proposal}.
 *
 * <p>{@code ProposalMessage} não tem repository próprio: pertence a este agregado e é
 * gerenciada por cascade.
 */
public interface ProposalRepository extends JpaRepository<Proposal, Long> {

    /**
     * Propostas em que o usuário participa, nos dois papéis.
     *
     * <p>Uma consulta só, e não uma por papel: para quem usa a API, "minhas propostas" é uma
     * lista única — o mesmo usuário pode ser cliente em uma negociação e corretor em outra, e
     * paginar duas listas separadas seria problema do cliente da API, não solução.
     */
    @Query("""
            SELECT p FROM Proposal p
            WHERE (p.customer.id = :userId OR p.listing.realtor.id = :userId)
              AND (:status IS NULL OR p.status = :status)
            """)
    Page<Proposal> findByParticipantId(
            @Param("userId") Long userId,
            @Param("status") ProposalStatus status,
            Pageable pageable);

    /**
     * Houve negociação entre este cliente e este corretor?
     *
     * <p>É a porta de entrada da avaliação: a reputação só vale se for difícil de fabricar, e
     * ter negociado é o análogo da "compra verificada". Basta ter existido a proposta -- não
     * precisa ter sido aceita, porque um corretor que sumiu depois de receber a proposta também
     * merece ser avaliado.
     */
    @Query("""
            SELECT COUNT(p) > 0 FROM Proposal p
            WHERE p.customer.id = :customerId
              AND p.listing.realtor.id = :realtorId
            """)
    boolean hasNegotiationBetween(
            @Param("customerId") Long customerId, @Param("realtorId") Long realtorId);

    /**
     * O usuário participa desta negociação?
     *
     * <p>Predicado no banco em vez de carregar o agregado: a checagem roda a cada escrita,
     * fora de transação, e navegar até {@code listing.realtor} traria proxies desanexados —
     * mesma razão de {@code ListingRepository.findRealtorIdById}.
     */
    @Query("""
            SELECT COUNT(p) > 0 FROM Proposal p
            WHERE p.id = :proposalId
              AND (p.customer.id = :userId OR p.listing.realtor.id = :userId)
            """)
    boolean isParticipant(@Param("proposalId") Long proposalId, @Param("userId") Long userId);
}
