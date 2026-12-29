package com.corretoria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.corretoria.entity.RealtorFollow;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RealtorProfileServiceTest {

    private static final Long REALTOR_ID = 1L;
    private static final Long VIEWER_ID = 2L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private RealtorFollowRepository realtorFollowRepository;

    @Mock
    private ListingRepository listingRepository;

    @Mock
    private UserSecurity userSecurity;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC);

    @InjectMocks
    private RealtorProfileService realtorProfileService;

    private static User aUser(Long id, RoleName role) {
        User user = new User();
        user.setId(id);
        user.setName("Rafael Nogueira");
        user.addRole(new Role(role));
        return user;
    }

    @Test
    @DisplayName("findById - corretor em destaque, seguido por quem consulta - reúne reputação e vínculo")
    void shouldBuildProfile() {
        User realtor = aUser(REALTOR_ID, RoleName.ROLE_REALTOR);
        realtor.setHighlightedUntil(LocalDateTime.of(2027, 1, 10, 0, 0));
        given(userRepository.findById(REALTOR_ID)).willReturn(Optional.of(realtor));
        given(reviewRepository.findAverageScoreByRealtorId(REALTOR_ID)).willReturn(Optional.of(4.5));
        given(reviewRepository.countByRealtorId(REALTOR_ID)).willReturn(8L);
        given(realtorFollowRepository.countByRealtorId(REALTOR_ID)).willReturn(31L);
        given(listingRepository.countByRealtorIdAndStatus(REALTOR_ID, ListingStatus.ACTIVE))
                .willReturn(6L);
        given(userSecurity.findAuthenticatedUser(null))
                .willReturn(Optional.of(aUser(VIEWER_ID, RoleName.ROLE_CUSTOMER)));
        given(realtorFollowRepository.findByCustomerIdAndRealtorId(VIEWER_ID, REALTOR_ID))
                .willReturn(Optional.of(new RealtorFollow()));

        assertThat(realtorProfileService.findById(REALTOR_ID, null)).isEqualTo(
                new RealtorProfileResponse(REALTOR_ID, "Rafael Nogueira", true, 4.5, 8, 31, 6,
                        true, null));
    }

    @Test
    @DisplayName("findById - id de cliente - responde como inexistente")
    void shouldHideCustomers() {
        given(userRepository.findById(VIEWER_ID))
                .willReturn(Optional.of(aUser(VIEWER_ID, RoleName.ROLE_CUSTOMER)));

        assertThatThrownBy(() -> realtorProfileService.findById(VIEWER_ID, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Corretor não encontrado");
    }
}
