package com.corretoria.vo.v1.request;

import com.corretoria.enums.SubscriptionStatus;

/** Filtro da fila de assinaturas do administrador. */
public record RealtorSubscriptionSearchRequest(SubscriptionStatus status) {

    /** Sem filtro explícito, a fila mostra o que espera conferência. */
    public SubscriptionStatus effectiveStatus() {
        return status == null ? SubscriptionStatus.PENDING : status;
    }
}
