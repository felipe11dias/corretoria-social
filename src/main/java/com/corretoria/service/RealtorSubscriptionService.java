package com.corretoria.service;

import com.corretoria.entity.RealtorSubscription;
import com.corretoria.entity.User;
import com.corretoria.enums.NotificationType;
import com.corretoria.enums.SubscriptionStatus;
import com.corretoria.exception.DuplicateResourceException;
import com.corretoria.exception.ForbiddenOperationException;
import com.corretoria.exception.ResourceNotFoundException;
import com.corretoria.mapper.RealtorSubscriptionMapper;
import com.corretoria.repository.RealtorSubscriptionRepository;
import com.corretoria.security.UserSecurity;
import com.corretoria.vo.shared.NotificationContent;
import com.corretoria.vo.v1.request.RealtorSubscriptionSearchRequest;
import com.corretoria.vo.v1.request.RealtorSubscriptionStatusUpdateRequest;
import com.corretoria.vo.v1.response.PaymentInstructionResponse;
import com.corretoria.vo.v1.response.RealtorSubscriptionResponse;
import com.corretoria.vo.v1.response.SubscriptionPlanResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio da assinatura do corretor.
 *
 * <p>Assinar compra destaque visual, e só isso: a ordem da busca, a avaliação e o alcance das
 * propostas são iguais para todos. O período é pré-pago e não renova sozinho.
 */
@Service
public class RealtorSubscriptionService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final RealtorSubscriptionRepository realtorSubscriptionRepository;
    private final RealtorSubscriptionMapper realtorSubscriptionMapper;
    private final SubscriptionProperties subscriptionProperties;
    private final PaymentInstructionService paymentInstructionService;
    private final NotificationService notificationService;
    private final UserSecurity userSecurity;
    private final Clock clock;

    public RealtorSubscriptionService(
            RealtorSubscriptionRepository realtorSubscriptionRepository,
            RealtorSubscriptionMapper realtorSubscriptionMapper,
            SubscriptionProperties subscriptionProperties,
            PaymentInstructionService paymentInstructionService,
            NotificationService notificationService,
            UserSecurity userSecurity,
            Clock clock) {
        this.realtorSubscriptionRepository = realtorSubscriptionRepository;
        this.realtorSubscriptionMapper = realtorSubscriptionMapper;
        this.subscriptionProperties = subscriptionProperties;
        this.paymentInstructionService = paymentInstructionService;
        this.notificationService = notificationService;
        this.userSecurity = userSecurity;
        this.clock = clock;
    }

    public SubscriptionPlanResponse currentPlan() {
        return new SubscriptionPlanResponse(
                subscriptionProperties.price(), subscriptionProperties.periodInDays());
    }

    /**
     * Pede um período de destaque, com o preço do plano em vigor.
     *
     * <p>Pedir com uma assinatura ativa é renovar com antecedência; o que não se permite é ter
     * dois pedidos em aberto, que seriam duas cobranças do mesmo período.
     */
    @Transactional
    public RealtorSubscriptionResponse subscribe(Authentication authentication) {
        User realtor = userSecurity.getAuthenticatedUser(authentication);
        ensureThereIsNoPendingSubscription(realtor);

        RealtorSubscription subscription = new RealtorSubscription();
        subscription.setRealtor(realtor);
        subscription.setPrice(subscriptionProperties.price());
        subscription.setPeriodInDays(subscriptionProperties.periodInDays());

        return toResponse(realtorSubscriptionRepository.save(subscription));
    }

    @Transactional(readOnly = true)
    public Page<RealtorSubscriptionResponse> findMine(
            Authentication authentication, Pageable pageable) {

        User realtor = userSecurity.getAuthenticatedUser(authentication);
        return realtorSubscriptionRepository.findByRealtorId(realtor.getId(), pageable)
                .map(this::toResponse);
    }

    /** Fila de conferência do administrador. */
    @Transactional(readOnly = true)
    public Page<RealtorSubscriptionResponse> findQueue(
            RealtorSubscriptionSearchRequest request, Pageable pageable) {

        return realtorSubscriptionRepository.findByStatus(request.effectiveStatus(), pageable)
                .map(this::toResponse);
    }

    /**
     * Ativa ou cancela a assinatura.
     *
     * <p>Ativar é do administrador, porque é afirmar que o pagamento chegou. Cancelar um pedido
     * pendente é do corretor também; encerrar um período já pago, só do administrador.
     */
    @Transactional
    public RealtorSubscriptionResponse changeStatus(
            Long id, RealtorSubscriptionStatusUpdateRequest request, Authentication authentication) {

        RealtorSubscription subscription = realtorSubscriptionRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.realtorSubscription(id));
        boolean admin = userSecurity.isAdmin(authentication);

        switch (request.status()) {
            case ACTIVE -> activate(subscription, admin);
            case CANCELED -> cancel(subscription, admin);
            case PENDING -> throw ForbiddenOperationException.paymentCannotReturnToPending();
        }

        return toResponse(subscription);
    }

    /** O período começa quando o anterior termina: renovar antes não desperdiça dias pagos. */
    private void activate(RealtorSubscription subscription, boolean admin) {
        if (!admin) {
            throw ForbiddenOperationException.onlyAdminConfirmsPayment();
        }
        if (subscription.getStatus() != SubscriptionStatus.PENDING) {
            throw ForbiddenOperationException.paymentAlreadyDecided();
        }

        User realtor = subscription.getRealtor();
        LocalDateTime now = LocalDateTime.now(clock);
        subscription.activateFrom(
                realtor.isHighlightedAt(now) ? realtor.getHighlightedUntil() : now);
        realtor.setHighlightedUntil(subscription.getEndsAt());

        notificationService.notify(realtor, NotificationContent.of(
                NotificationType.SUBSCRIPTION_ACTIVATED,
                "Pagamento confirmado. Seus anúncios ficam em destaque até %s."
                        .formatted(subscription.getEndsAt().format(DATE)))
                .withAmount(subscription.getPrice()));
    }

    private void cancel(RealtorSubscription subscription, boolean admin) {
        SubscriptionStatus previous = subscription.getStatus();
        if (previous == SubscriptionStatus.CANCELED) {
            throw ForbiddenOperationException.paymentAlreadyDecided();
        }
        if (previous == SubscriptionStatus.ACTIVE && !admin) {
            throw ForbiddenOperationException.onlyAdminEndsPaidPeriod();
        }

        subscription.setStatus(SubscriptionStatus.CANCELED);
        if (previous == SubscriptionStatus.ACTIVE) {
            restoreHighlight(subscription.getRealtor());
        }
    }

    /** Volta o destaque ao que resta pago, ou o encerra quando não resta nada. */
    private void restoreHighlight(User realtor) {
        // O flush grava o cancelamento antes da consulta, que senão devolveria a própria
        // assinatura recém-cancelada.
        realtorSubscriptionRepository.flush();
        realtor.setHighlightedUntil(realtorSubscriptionRepository
                .findFirstByRealtorIdAndStatusOrderByEndsAtDesc(
                        realtor.getId(), SubscriptionStatus.ACTIVE)
                .map(RealtorSubscription::getEndsAt)
                .orElse(null));
    }

    private void ensureThereIsNoPendingSubscription(User realtor) {
        if (realtorSubscriptionRepository.existsByRealtorIdAndStatus(
                realtor.getId(), SubscriptionStatus.PENDING)) {
            throw DuplicateResourceException.pendingSubscription();
        }
    }

    private RealtorSubscriptionResponse toResponse(RealtorSubscription subscription) {
        PaymentInstructionResponse instruction =
                subscription.getStatus() == SubscriptionStatus.PENDING
                        ? paymentInstructionService.forSubscription(subscription.getId())
                        : null;
        return realtorSubscriptionMapper.toResponse(subscription, instruction);
    }
}
