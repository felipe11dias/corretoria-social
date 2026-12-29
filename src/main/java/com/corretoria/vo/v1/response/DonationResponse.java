package com.corretoria.vo.v1.response;

import com.corretoria.enums.DonationStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Doação, vista pelo próprio doador ou pelo administrador.
 *
 * @param donor              quem doou; nulo se a pessoa excluiu a conta
 * @param paymentInstruction como pagar; presente só enquanto a doação está pendente
 */
public record DonationResponse(
        Long id,
        UserSummaryResponse donor,
        BigDecimal amount,
        boolean publiclyVisible,
        DonationStatus status,
        PaymentInstructionResponse paymentInstruction,
        LocalDateTime createdAt,
        LocalDateTime confirmedAt) {
}
