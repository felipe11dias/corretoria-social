package com.corretoria.service;

import com.corretoria.entity.Donation;
import com.corretoria.entity.User;
import com.corretoria.enums.DonationStatus;
import com.corretoria.enums.NotificationType;
import com.corretoria.exception.ForbiddenOperationException;
import com.corretoria.exception.ResourceNotFoundException;
import com.corretoria.mapper.DonationMapper;
import com.corretoria.repository.DonationRepository;
import com.corretoria.security.UserSecurity;
import com.corretoria.util.MoneyUtils;
import com.corretoria.vo.shared.NotificationContent;
import com.corretoria.vo.v1.request.DonationCreationRequest;
import com.corretoria.vo.v1.request.DonationSearchRequest;
import com.corretoria.vo.v1.request.DonationStatusUpdateRequest;
import com.corretoria.vo.v1.response.DonationResponse;
import com.corretoria.vo.v1.response.PaymentInstructionResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio da doação.
 *
 * <p>Registrar uma doação é declarar a intenção de pagar; quem afirma que o dinheiro chegou é o
 * administrador. Sem essa separação, qualquer pessoa subiria no ranking sem ter doado.
 */
@Service
public class DonationService {

    private final DonationRepository donationRepository;
    private final DonationMapper donationMapper;
    private final PaymentInstructionService paymentInstructionService;
    private final NotificationService notificationService;
    private final UserSecurity userSecurity;
    private final Clock clock;

    public DonationService(
            DonationRepository donationRepository,
            DonationMapper donationMapper,
            PaymentInstructionService paymentInstructionService,
            NotificationService notificationService,
            UserSecurity userSecurity,
            Clock clock) {
        this.donationRepository = donationRepository;
        this.donationMapper = donationMapper;
        this.paymentInstructionService = paymentInstructionService;
        this.notificationService = notificationService;
        this.userSecurity = userSecurity;
        this.clock = clock;
    }

    /** Registra a doação e devolve como pagá-la. */
    @Transactional
    public DonationResponse create(
            DonationCreationRequest request, Authentication authentication) {

        Donation donation = donationMapper.toEntity(request);
        donation.setDonor(userSecurity.getAuthenticatedUser(authentication));

        return toResponse(donationRepository.save(donation));
    }

    @Transactional(readOnly = true)
    public Page<DonationResponse> findMine(Authentication authentication, Pageable pageable) {
        User donor = userSecurity.getAuthenticatedUser(authentication);

        return donationRepository.findByDonorId(donor.getId(), pageable).map(this::toResponse);
    }

    /** Fila de conferência do administrador. */
    @Transactional(readOnly = true)
    public Page<DonationResponse> findQueue(DonationSearchRequest request, Pageable pageable) {
        return donationRepository.findByStatus(request.effectiveStatus(), pageable)
                .map(this::toResponse);
    }

    /**
     * Confirma ou cancela a doação pendente.
     *
     * <p>O administrador faz as duas coisas; o doador só cancela. A posse já foi conferida no
     * {@code @PreAuthorize}: aqui fica o que depende do desfecho pedido.
     */
    @Transactional
    public DonationResponse changeStatus(
            Long id, DonationStatusUpdateRequest request, Authentication authentication) {

        Donation donation = donationRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.donation(id));
        ensureDonationIsPending(donation);

        switch (request.status()) {
            case CONFIRMED -> confirm(donation, authentication);
            case CANCELED -> donation.setStatus(DonationStatus.CANCELED);
            case PENDING -> throw ForbiddenOperationException.paymentCannotReturnToPending();
        }

        return toResponse(donationRepository.save(donation));
    }

    private void confirm(Donation donation, Authentication authentication) {
        if (!userSecurity.isAdmin(authentication)) {
            throw ForbiddenOperationException.onlyAdminConfirmsPayment();
        }
        donation.setStatus(DonationStatus.CONFIRMED);
        donation.setConfirmedAt(LocalDateTime.now(clock));

        if (donation.getDonor() != null) {
            notificationService.notify(donation.getDonor(), NotificationContent.of(
                    NotificationType.DONATION_CONFIRMED,
                    "Recebemos a sua doação de %s. Obrigado por apoiar a Corretoria."
                            .formatted(MoneyUtils.formatReais(donation.getAmount())))
                    .withAmount(donation.getAmount()));
        }
    }

    private void ensureDonationIsPending(Donation donation) {
        if (donation.getStatus() != DonationStatus.PENDING) {
            throw ForbiddenOperationException.paymentAlreadyDecided();
        }
    }

    private DonationResponse toResponse(Donation donation) {
        PaymentInstructionResponse instruction = donation.getStatus() == DonationStatus.PENDING
                ? paymentInstructionService.forDonation(donation.getId())
                : null;
        return donationMapper.toResponse(donation, instruction);
    }
}
