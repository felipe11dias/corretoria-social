package com.corretoria.vo.v1.request;

import com.corretoria.enums.SubscriptionStatus;
import jakarta.validation.constraints.NotNull;

/** Desfecho da assinatura: {@code ACTIVE} ou {@code CANCELED}. */
public record RealtorSubscriptionStatusUpdateRequest(

        @NotNull(message = "A situação da assinatura é obrigatória")
        SubscriptionStatus status) {
}
