package com.corretoria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.corretoria.entity.RealtorSubscription;
import com.corretoria.entity.User;
import com.corretoria.enums.SubscriptionStatus;
import com.corretoria.exception.DuplicateResourceException;
import com.corretoria.exception.ForbiddenOperationException;
import com.corretoria.mapper.RealtorSubscriptionMapper;
import com.corretoria.repository.RealtorSubscriptionRepository;
import com.corretoria.security.UserSecurity;
import com.corretoria.vo.shared.NotificationContent;
import com.corretoria.vo.v1.request.RealtorSubscriptionStatusUpdateRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RealtorSubscriptionServiceTest {

    private static final Long SUBSCRIPTION_ID = 7L;
    private static final Long REALTOR_ID = 1L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 29, 10, 0);

    @Mock
    private RealtorSubscriptionRepository realtorSubscriptionRepository;

    @Mock
    private RealtorSubscriptionMapper realtorSubscriptionMapper;

    @Mock
    private PaymentInstructionService paymentInstructionService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private UserSecurity userSecurity;

    private RealtorSubscriptionService realtorSubscriptionService;

    @BeforeEach
    void createService() {
        // À mão, e não por @InjectMocks: as propriedades são um record, que não se substitui.
        realtorSubscriptionService = new RealtorSubscriptionService(
                realtorSubscriptionRepository,
                realtorSubscriptionMapper,
                new SubscriptionProperties(new BigDecimal("49.90"), 30),
                paymentInstructionService,
                notificationService,
                userSecurity,
                Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC));
    }

    private static User aRealtor(LocalDateTime highlightedUntil) {
        User realtor = new User();
        realtor.setId(REALTOR_ID);
        realtor.setHighlightedUntil(highlightedUntil);
        return realtor;
    }

    private RealtorSubscription givenStored(SubscriptionStatus status, User realtor) {
        RealtorSubscription subscription = new RealtorSubscription();
        subscription.setId(SUBSCRIPTION_ID);
        subscription.setRealtor(realtor);
        subscription.setPrice(new BigDecimal("49.90"));
        subscription.setPeriodInDays(30);
        subscription.setStatus(status);
        given(realtorSubscriptionRepository.findById(SUBSCRIPTION_ID))
                .willReturn(Optional.of(subscription));
        return subscription;
    }

    private void changeStatusTo(SubscriptionStatus status) {
        realtorSubscriptionService.changeStatus(
                SUBSCRIPTION_ID, new RealtorSubscriptionStatusUpdateRequest(status), null);
    }

    @Nested
    @DisplayName("subscribe")
    class Subscribe {

        @Test
        @DisplayName("subscribe - corretor sem pedido em aberto - copia preço e período do plano")
        void shouldCopyThePlanInForce() {
            given(userSecurity.getAuthenticatedUser(null)).willReturn(aRealtor(null));
            given(realtorSubscriptionRepository.save(any())).willAnswer(call -> call.getArgument(0));

            realtorSubscriptionService.subscribe(null);

            ArgumentCaptor<RealtorSubscription> saved =
                    ArgumentCaptor.forClass(RealtorSubscription.class);
            then(realtorSubscriptionRepository).should().save(saved.capture());
            assertThat(saved.getValue().getPrice()).isEqualByComparingTo("49.90");
            assertThat(saved.getValue().getPeriodInDays()).isEqualTo(30);
            assertThat(saved.getValue().getStatus()).isEqualTo(SubscriptionStatus.PENDING);
        }

        @Test
        @DisplayName("subscribe - pedido já aguardando pagamento - lança DuplicateResourceException")
        void shouldRejectSecondPendingRequest() {
            given(userSecurity.getAuthenticatedUser(null)).willReturn(aRealtor(null));
            given(realtorSubscriptionRepository.existsByRealtorIdAndStatus(
                    REALTOR_ID, SubscriptionStatus.PENDING)).willReturn(true);

            assertThatThrownBy(() -> realtorSubscriptionService.subscribe(null))
                    .isInstanceOf(DuplicateResourceException.class);

            then(realtorSubscriptionRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("changeStatus")
    class ChangeStatus {

        @Test
        @DisplayName("changeStatus - administrador ativa a primeira - destaque de 30 dias a partir de agora")
        void shouldHighlightFromNow() {
            User realtor = aRealtor(null);
            givenStored(SubscriptionStatus.PENDING, realtor);
            given(userSecurity.isAdmin(null)).willReturn(true);

            changeStatusTo(SubscriptionStatus.ACTIVE);

            assertThat(realtor.getHighlightedUntil()).isEqualTo(NOW.plusDays(30));
            ArgumentCaptor<NotificationContent> content =
                    ArgumentCaptor.forClass(NotificationContent.class);
            then(notificationService).should().notify(eq(realtor), content.capture());
            assertThat(content.getValue().message()).contains("28/01/2027");
        }

        @Test
        @DisplayName("changeStatus - renovação antecipada - começa quando o período atual termina")
        void shouldNotWastePaidDays() {
            User realtor = aRealtor(NOW.plusDays(10));
            RealtorSubscription renewal = givenStored(SubscriptionStatus.PENDING, realtor);
            given(userSecurity.isAdmin(null)).willReturn(true);

            changeStatusTo(SubscriptionStatus.ACTIVE);

            assertThat(renewal.getStartsAt()).isEqualTo(NOW.plusDays(10));
            assertThat(realtor.getHighlightedUntil()).isEqualTo(NOW.plusDays(40));
        }

        @Test
        @DisplayName("changeStatus - destaque já vencido - recomeça de agora, não do vencimento")
        void shouldRestartFromNowWhenExpired() {
            User realtor = aRealtor(NOW.minusDays(5));
            givenStored(SubscriptionStatus.PENDING, realtor);
            given(userSecurity.isAdmin(null)).willReturn(true);

            changeStatusTo(SubscriptionStatus.ACTIVE);

            assertThat(realtor.getHighlightedUntil()).isEqualTo(NOW.plusDays(30));
        }

        @Test
        @DisplayName("changeStatus - corretor tenta ativar a própria - lança ForbiddenOperationException")
        void shouldNotLetRealtorActivate() {
            User realtor = aRealtor(null);
            givenStored(SubscriptionStatus.PENDING, realtor);

            assertThatThrownBy(() -> changeStatusTo(SubscriptionStatus.ACTIVE))
                    .isInstanceOf(ForbiddenOperationException.class);

            assertThat(realtor.getHighlightedUntil()).isNull();
        }

        @Test
        @DisplayName("changeStatus - corretor desiste do pedido pendente - permite")
        void shouldLetRealtorCancelPending() {
            RealtorSubscription subscription =
                    givenStored(SubscriptionStatus.PENDING, aRealtor(null));

            changeStatusTo(SubscriptionStatus.CANCELED);

            assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.CANCELED);
        }

        @Test
        @DisplayName("changeStatus - corretor encerra período já pago - lança ForbiddenOperationException")
        void shouldNotLetRealtorEndPaidPeriod() {
            givenStored(SubscriptionStatus.ACTIVE, aRealtor(NOW.plusDays(10)));

            assertThatThrownBy(() -> changeStatusTo(SubscriptionStatus.CANCELED))
                    .isInstanceOf(ForbiddenOperationException.class);
        }

        @Test
        @DisplayName("changeStatus - administrador encerra a única ativa - o destaque acaba")
        void shouldRemoveHighlightWhenNothingPaidRemains() {
            User realtor = aRealtor(NOW.plusDays(10));
            givenStored(SubscriptionStatus.ACTIVE, realtor);
            given(userSecurity.isAdmin(null)).willReturn(true);
            given(realtorSubscriptionRepository.findFirstByRealtorIdAndStatusOrderByEndsAtDesc(
                    REALTOR_ID, SubscriptionStatus.ACTIVE)).willReturn(Optional.empty());

            changeStatusTo(SubscriptionStatus.CANCELED);

            assertThat(realtor.getHighlightedUntil()).isNull();
        }
    }
}
