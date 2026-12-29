package com.corretoria.security;

import com.corretoria.repository.RealtorSubscriptionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Posse da assinatura, usada no {@code @PreAuthorize}. */
@Component
public class RealtorSubscriptionSecurity {

    private final RealtorSubscriptionRepository realtorSubscriptionRepository;
    private final UserSecurity userSecurity;

    public RealtorSubscriptionSecurity(
            RealtorSubscriptionRepository realtorSubscriptionRepository,
            UserSecurity userSecurity) {
        this.realtorSubscriptionRepository = realtorSubscriptionRepository;
        this.userSecurity = userSecurity;
    }

    /** A assinatura é de quem está autenticado? */
    public boolean isOwner(Long id, Authentication authentication) {
        return id != null && realtorSubscriptionRepository.findRealtorIdById(id)
                .filter(realtorId -> userSecurity.isSelf(realtorId, authentication))
                .isPresent();
    }
}
