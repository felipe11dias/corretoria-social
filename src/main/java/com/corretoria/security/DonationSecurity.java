package com.corretoria.security;

import com.corretoria.repository.DonationRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Posse da doação, usada no {@code @PreAuthorize}. */
@Component
public class DonationSecurity {

    private final DonationRepository donationRepository;
    private final UserSecurity userSecurity;

    public DonationSecurity(DonationRepository donationRepository, UserSecurity userSecurity) {
        this.donationRepository = donationRepository;
        this.userSecurity = userSecurity;
    }

    /** A doação é de quem está autenticado? */
    public boolean isDonor(Long id, Authentication authentication) {
        return id != null && donationRepository.findDonorIdById(id)
                .filter(donorId -> userSecurity.isSelf(donorId, authentication))
                .isPresent();
    }
}
