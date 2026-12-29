package com.corretoria.vo.v1.response;

import com.corretoria.enums.NotificationType;
import com.corretoria.enums.ProposalStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Notificação in-app.
 *
 * <p>Carrega a mensagem já redigida no momento do fato: é o que mantém o histórico legível
 * mesmo depois de o anúncio que a originou mudar de preço ou sair do ar. Os demais dados vão em
 * campos próprios para que o cliente da API monte título, preço e link sem interpretar o texto.
 *
 * <p>Os ids são o destino do link e ficam nulos se o recurso for excluído. Título, valor,
 * situação e nomes são fotografia do momento do aviso e não mudam depois. Todos são nulos quando
 * não se aplicam ao tipo e nas notificações anteriores à existência desses campos.
 *
 * @param actorId   quem praticou o ato; nulo quando o aviso parte do próprio sistema
 * @param amount    valor da proposta ou, em {@code SEARCH_MATCH}, preço do anúncio
 */
public record NotificationResponse(
        Long id,
        NotificationType type,
        String message,
        boolean read,
        LocalDateTime createdAt,
        Long listingId,
        Long proposalId,
        Long reviewId,
        Long listingReportId,
        Long actorId,
        String actorName,
        String listingTitle,
        String savedSearchTitle,
        BigDecimal amount,
        ProposalStatus proposalStatus) {
}
