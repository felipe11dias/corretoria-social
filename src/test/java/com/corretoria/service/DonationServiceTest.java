package com.corretoria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.corretoria.entity.Donation;
import com.corretoria.entity.User;
import com.corretoria.enums.DonationStatus;
import com.corretoria.enums.NotificationType;
import com.corretoria.exception.ForbiddenOperationException;
import com.corretoria.mapper.DonationMapper;
import com.corretoria.repository.DonationRepository;
import com.corretoria.security.UserSecurity;
import com.corretoria.vo.shared.NotificationContent;
import com.corretoria.vo.v1.request.DonationCreationRequest;
import com.corretoria.vo.v1.request.DonationStatusUpdateRequest;
import com.corretoria.vo.v1.response.DonationResponse;
import com.corretoria.vo.v1.response.PaymentInstructionResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DonationServiceTest {

    private static final Long DONATION_ID = 12L;
    private static final PaymentInstructionResponse INSTRUCTION =
            new PaymentInstructionResponse("chave", "Corretoria", "DOACAO-12");

    @Mock
    private DonationRepository donationRepository;

    @Spy
    private DonationMapper donationMapper = Mappers.getMapper(DonationMapper.class);

    @Mock
    private PaymentInstructionService paymentInstructionService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private UserSecurity userSecurity;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC);

    @InjectMocks
    private DonationService donationService;

    @Captor
    private ArgumentCaptor<NotificationContent> contentCaptor;

    private static User aDonor() {
        User donor = new User();
        donor.setId(2L);
        donor.setName("Marina Alves");
        return donor;
    }

    private static Donation aDonation(DonationStatus status) {
        Donation donation = new Donation();
        donation.setId(DONATION_ID);
        donation.setDonor(aDonor());
        donation.setAmount(new BigDecimal("50.00"));
        donation.setStatus(status);
        return donation;
    }

    private void givenStored(Donation donation) {
        given(donationRepository.findById(DONATION_ID)).willReturn(Optional.of(donation));
    }

    @Test
    @DisplayName("create - valor válido - nasce pendente, do usuário do token, com instrução de pagamento")
    void shouldCreatePendingDonation() {
        User donor = aDonor();
        given(userSecurity.getAuthenticatedUser(null)).willReturn(donor);
        given(donationRepository.save(any())).willAnswer(call -> {
            Donation donation = call.getArgument(0);
            donation.setId(DONATION_ID);
            assertThat(donation.getDonor()).isSameAs(donor);
            return donation;
        });
        given(paymentInstructionService.forDonation(DONATION_ID)).willReturn(INSTRUCTION);

        DonationResponse response = donationService.create(
                new DonationCreationRequest(new BigDecimal("50.00"), true), null);

        assertThat(response.status()).isEqualTo(DonationStatus.PENDING);
        assertThat(response.publiclyVisible()).isTrue();
        assertThat(response.paymentInstruction()).isEqualTo(INSTRUCTION);
        // Registrar não é receber: ninguém é avisado de confirmação ainda.
        then(notificationService).shouldHaveNoInteractions();
    }

    @Nested
    @DisplayName("changeStatus")
    class ChangeStatus {

        @Test
        @DisplayName("changeStatus - administrador confirma - registra a data e avisa o doador")
        void shouldConfirmAndNotifyDonor() {
            Donation donation = aDonation(DonationStatus.PENDING);
            givenStored(donation);
            given(userSecurity.isAdmin(null)).willReturn(true);
            given(donationRepository.save(donation)).willReturn(donation);

            DonationResponse response = donationService.changeStatus(
                    DONATION_ID, new DonationStatusUpdateRequest(DonationStatus.CONFIRMED), null);

            assertThat(donation.getConfirmedAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 10, 0));
            assertThat(response.paymentInstruction()).isNull();
            then(notificationService).should()
                    .notify(eq(donation.getDonor()), contentCaptor.capture());
            assertThat(contentCaptor.getValue().type())
                    .isEqualTo(NotificationType.DONATION_CONFIRMED);
            assertThat(contentCaptor.getValue().message()).contains("R$ 50,00");
        }

        @Test
        @DisplayName("changeStatus - doador tenta confirmar a própria - lança ForbiddenOperationException")
        void shouldNotLetDonorConfirm() {
            // Sem isto qualquer pessoa subiria no ranking sem ter doado.
            Donation donation = aDonation(DonationStatus.PENDING);
            givenStored(donation);
            given(userSecurity.isAdmin(null)).willReturn(false);

            assertThatThrownBy(() -> donationService.changeStatus(
                    DONATION_ID, new DonationStatusUpdateRequest(DonationStatus.CONFIRMED), null))
                    .isInstanceOf(ForbiddenOperationException.class);

            assertThat(donation.getStatus()).isEqualTo(DonationStatus.PENDING);
            then(donationRepository).should(never()).save(any());
        }

        @Test
        @DisplayName("changeStatus - doador cancela a pendente - permite, sem aviso")
        void shouldLetDonorCancel() {
            Donation donation = aDonation(DonationStatus.PENDING);
            givenStored(donation);
            given(donationRepository.save(donation)).willReturn(donation);

            donationService.changeStatus(
                    DONATION_ID, new DonationStatusUpdateRequest(DonationStatus.CANCELED), null);

            assertThat(donation.getStatus()).isEqualTo(DonationStatus.CANCELED);
            then(notificationService).shouldHaveNoInteractions();
        }

        @ParameterizedTest
        @EnumSource(value = DonationStatus.class, names = {"CONFIRMED", "CANCELED"})
        @DisplayName("changeStatus - doação já concluída - lança ForbiddenOperationException")
        void shouldRejectDecidingTwice(DonationStatus current) {
            givenStored(aDonation(current));

            assertThatThrownBy(() -> donationService.changeStatus(
                    DONATION_ID, new DonationStatusUpdateRequest(DonationStatus.CANCELED), null))
                    .isInstanceOf(ForbiddenOperationException.class);
        }

        @Test
        @DisplayName("changeStatus - doador que excluiu a conta - confirma sem avisar ninguém")
        void shouldConfirmWithoutDonor() {
            Donation donation = aDonation(DonationStatus.PENDING);
            donation.setDonor(null);
            givenStored(donation);
            given(userSecurity.isAdmin(null)).willReturn(true);
            given(donationRepository.save(donation)).willReturn(donation);

            donationService.changeStatus(
                    DONATION_ID, new DonationStatusUpdateRequest(DonationStatus.CONFIRMED), null);

            assertThat(donation.getStatus()).isEqualTo(DonationStatus.CONFIRMED);
            then(notificationService).shouldHaveNoInteractions();
        }
    }
}
