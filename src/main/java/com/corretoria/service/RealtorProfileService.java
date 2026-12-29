package com.corretoria.service;

import com.corretoria.entity.Role;
import com.corretoria.entity.User;
import com.corretoria.enums.ListingStatus;
import com.corretoria.enums.RoleName;
import com.corretoria.exception.ResourceNotFoundException;
import com.corretoria.repository.ListingRepository;
import com.corretoria.repository.RealtorFollowRepository;
import com.corretoria.repository.ReviewRepository;
import com.corretoria.repository.UserRepository;
import com.corretoria.security.UserSecurity;
import com.corretoria.vo.v1.response.RealtorProfileResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Perfil público do corretor: nome, reputação e atividade, sem dado de contato. */
@Service
public class RealtorProfileService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final RealtorFollowRepository realtorFollowRepository;
    private final ListingRepository listingRepository;
    private final UserSecurity userSecurity;
    private final Clock clock;

    public RealtorProfileService(
            UserRepository userRepository,
            ReviewRepository reviewRepository,
            RealtorFollowRepository realtorFollowRepository,
            ListingRepository listingRepository,
            UserSecurity userSecurity,
            Clock clock) {
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.realtorFollowRepository = realtorFollowRepository;
        this.listingRepository = listingRepository;
        this.userSecurity = userSecurity;
        this.clock = clock;
    }

    /**
     * Perfil por id.
     *
     * <p>Id de quem não é corretor responde como inexistente: confirmar que o usuário existe,
     * mas é cliente, entregaria o cadastro de quem nunca escolheu aparecer.
     */
    @Transactional(readOnly = true)
    public RealtorProfileResponse findById(Long id, Authentication authentication) {
        User realtor = userRepository.findById(id)
                .filter(this::hasRealtorRole)
                .orElseThrow(() -> ResourceNotFoundException.realtor(id));

        return new RealtorProfileResponse(
                realtor.getId(),
                realtor.getName(),
                realtor.isHighlightedAt(LocalDateTime.now(clock)),
                reviewRepository.findAverageScoreByRealtorId(id).orElse(0.0),
                reviewRepository.countByRealtorId(id),
                realtorFollowRepository.countByRealtorId(id),
                listingRepository.countByRealtorIdAndStatus(id, ListingStatus.ACTIVE),
                isFollowedBy(id, authentication),
                realtor.getCreatedAt());
    }

    private boolean isFollowedBy(Long realtorId, Authentication authentication) {
        return userSecurity.findAuthenticatedUser(authentication)
                .flatMap(viewer -> realtorFollowRepository
                        .findByCustomerIdAndRealtorId(viewer.getId(), realtorId))
                .isPresent();
    }

    private boolean hasRealtorRole(User user) {
        return user.getRoles().stream()
                .map(Role::getName)
                .anyMatch(RoleName.ROLE_REALTOR::equals);
    }
}
