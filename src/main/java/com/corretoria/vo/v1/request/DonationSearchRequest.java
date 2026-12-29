package com.corretoria.vo.v1.request;

import com.corretoria.enums.DonationStatus;

/** Filtro da fila de doações do administrador. */
public record DonationSearchRequest(DonationStatus status) {

    /** Sem filtro explícito, a fila mostra o que espera conferência. */
    public DonationStatus effectiveStatus() {
        return status == null ? DonationStatus.PENDING : status;
    }
}
