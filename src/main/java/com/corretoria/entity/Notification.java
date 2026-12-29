package com.corretoria.entity;

import com.corretoria.enums.NotificationType;
import com.corretoria.enums.ProposalStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * Notificação in-app de um usuário.
 *
 * <p>Agregado raiz. É a <strong>fonte de verdade</strong> do aviso: o e-mail é entrega
 * adicional, de melhor esforço, e um SMTP fora do ar não pode fazer o usuário perder o
 * registro.
 *
 * <p>Guarda a mensagem já redigida e uma fotografia dos dados que ela cita: assim o histórico
 * continua legível mesmo que o anúncio ou a proposta que a originou mude ou saia do ar.
 *
 * <p>Os recursos relacionados são guardados <strong>só pelo id</strong>, e não como associação:
 * quem lê a notificação quer o destino do link, não o objeto. O banco anula o id quando o
 * recurso é excluído. Todas essas colunas são {@code updatable = false} — a notificação só muda
 * de não lida para lida, e regravar um id lido antes da exclusão violaria a chave estrangeira.
 */
@Getter
@Setter
@Entity
@Table(name = "notifications")
public class Notification extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(
            name = "recipient_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_notifications_users"))
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private NotificationType type;

    @Column(name = "message", nullable = false, length = 1000)
    private String message;

    @Column(name = "read", nullable = false)
    private boolean read;

    @Column(name = "listing_id", updatable = false)
    private Long listingId;

    @Column(name = "proposal_id", updatable = false)
    private Long proposalId;

    @Column(name = "review_id", updatable = false)
    private Long reviewId;

    @Column(name = "listing_report_id", updatable = false)
    private Long listingReportId;

    /** Quem praticou o ato; nulo quando o aviso parte do próprio sistema. */
    @Column(name = "actor_id", updatable = false)
    private Long actorId;

    @Column(name = "actor_name", updatable = false)
    private String actorName;

    @Column(name = "listing_title", updatable = false)
    private String listingTitle;

    @Column(name = "saved_search_title", updatable = false)
    private String savedSearchTitle;

    /** Valor da proposta ou, no casamento de busca, preço do anúncio. */
    @Column(name = "amount", precision = 15, scale = 2, updatable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "proposal_status", length = 20, updatable = false)
    private ProposalStatus proposalStatus;

    /** Exigido pelo JPA e pelo MapStruct (ver {@link User#User()}). */
    public Notification() {
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Notification notification)) {
            return false;
        }
        return id != null && id.equals(notification.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
