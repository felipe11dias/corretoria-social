package com.corretoria.vo.shared;

import com.corretoria.enums.NotificationType;
import com.corretoria.enums.ProposalStatus;
import com.corretoria.util.ObjectUtils;
import java.math.BigDecimal;
import lombok.With;

/**
 * O que uma notificação diz e a que recurso ela se refere.
 *
 * <p><strong>Invariante:</strong> tipo e mensagem presentes. O resto é opcional, porque cada
 * tipo preenche só o que lhe cabe: um novo seguidor não tem anúncio nem valor.
 *
 * <p>Por causa dessa opcionalidade, nasce de {@link #of} e recebe o resto pelos métodos
 * {@code with...}, que devolvem cópia: no construtor canônico, a maior parte dos argumentos
 * seria {@code null} e trocar dois ids de posição compilaria sem aviso.
 *
 * @param actorId          quem praticou o ato; nulo quando o aviso parte do próprio sistema
 * @param listingTitle     título do anúncio no momento do aviso
 * @param savedSearchTitle título da busca salva que casou com o anúncio
 * @param amount           valor da proposta ou, no casamento de busca, preço do anúncio
 * @param proposalStatus   situação da proposta no momento do aviso
 */
@With
public record NotificationContent(
        NotificationType type,
        String message,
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

    public NotificationContent {
        ObjectUtils.requireNonNull(type, "O tipo da notificação é obrigatório");
        ObjectUtils.requireNonNull(message, "A mensagem da notificação é obrigatória");
    }

    /** Conteúdo só com o essencial; cada tipo acrescenta o que lhe cabe. */
    public static NotificationContent of(NotificationType type, String message) {
        return new NotificationContent(
                type, message, null, null, null, null, null, null, null, null, null, null);
    }
}
