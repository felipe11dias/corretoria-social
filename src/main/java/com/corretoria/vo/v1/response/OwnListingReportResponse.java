package com.corretoria.vo.v1.response;

import com.corretoria.enums.ReportReason;
import com.corretoria.enums.ReportStatus;
import java.time.LocalDateTime;

/**
 * Denúncia vista por quem a abriu.
 *
 * <p>Contrato separado do {@link ListingReportResponse} de propósito: quem decidiu e quantas
 * denúncias o anúncio acumula são informação da moderação, não do denunciante.
 *
 * @param decidedAt data da decisão; nula enquanto a denúncia está em aberto
 */
public record OwnListingReportResponse(
        Long id,
        ListingSummaryResponse listing,
        ReportReason reason,
        String detail,
        ReportStatus status,
        LocalDateTime createdAt,
        LocalDateTime decidedAt) {
}
