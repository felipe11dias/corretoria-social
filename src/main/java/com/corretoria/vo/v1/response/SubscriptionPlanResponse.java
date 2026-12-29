package com.corretoria.vo.v1.response;

import java.math.BigDecimal;

/** Plano em vigor: quanto custa e quantos dias de destaque compra. */
public record SubscriptionPlanResponse(BigDecimal price, int periodInDays) {
}
