package com.corretoria.repository;

import com.corretoria.entity.RealtorSubscription;
import com.corretoria.enums.SubscriptionStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acesso ao agregado raiz {@link RealtorSubscription}. */
public interface RealtorSubscriptionRepository extends JpaRepository<RealtorSubscription, Long> {

    Page<RealtorSubscription> findByRealtorId(Long realtorId, Pageable pageable);

    Page<RealtorSubscription> findByStatus(SubscriptionStatus status, Pageable pageable);

    boolean existsByRealtorIdAndStatus(Long realtorId, SubscriptionStatus status);

    /** A assinatura que termina por último, entre as que têm a situação informada. */
    Optional<RealtorSubscription> findFirstByRealtorIdAndStatusOrderByEndsAtDesc(
            Long realtorId, SubscriptionStatus status);

    /** Ver {@code ListingRepository.findRealtorIdById}: projeção para a checagem de posse. */
    @Query("SELECT s.realtor.id FROM RealtorSubscription s WHERE s.id = :id")
    Optional<Long> findRealtorIdById(@Param("id") Long id);
}
