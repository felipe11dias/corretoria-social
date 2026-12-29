package com.corretoria.vo.v1.response;

import com.corretoria.enums.SubscriptionStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Assinatura, vista pelo próprio corretor ou pelo administrador.
 *
 * @param startsAt           início do período; nulo até o pagamento ser confirmado
 * @param endsAt             fim do período; uma assinatura {@code ACTIVE} com fim no passado venceu
 * @param paymentInstruction como pagar; presente só enquanto a assinatura está pendente
 */
public record RealtorSubscriptionResponse(
        Long id,
        RealtorSummaryResponse realtor,
        BigDecimal price,
        int periodInDays,
        SubscriptionStatus status,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        PaymentInstructionResponse paymentInstruction,
        LocalDateTime createdAt) {
}
