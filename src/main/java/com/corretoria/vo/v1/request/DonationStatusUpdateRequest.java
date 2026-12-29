package com.corretoria.vo.v1.request;

import com.corretoria.enums.DonationStatus;
import jakarta.validation.constraints.NotNull;

/** Desfecho da doação: {@code CONFIRMED} ou {@code CANCELED}. */
public record DonationStatusUpdateRequest(

        @NotNull(message = "A situação da doação é obrigatória")
        DonationStatus status) {
}
