package com.corretoria.vo.v1.response;

import com.corretoria.enums.SupporterPeriod;
import java.math.BigDecimal;

/** Total recebido e quantas pessoas apoiaram no período, com os anônimos incluídos. */
public record SupporterSummaryResponse(
        SupporterPeriod period, BigDecimal totalAmount, long supporterCount) {
}
