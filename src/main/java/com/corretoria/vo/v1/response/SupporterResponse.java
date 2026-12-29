package com.corretoria.vo.v1.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Uma linha do ranking de apoiadores.
 *
 * <p>Só nome e valores, sem id: a lista é pública, e o que a pessoa aceitou mostrar foi isto.
 *
 * @param position colocação no período, a partir de 1
 */
public record SupporterResponse(
        long position,
        String name,
        BigDecimal totalAmount,
        long donationCount,
        LocalDateTime lastDonationAt) {
}
