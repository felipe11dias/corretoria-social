package com.corretoria.entity;

import com.corretoria.enums.SubscriptionStatus;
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
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * Período de destaque comprado por um corretor.
 *
 * <p>Preço e duração são copiados do plano no momento do pedido: mudar o plano depois não
 * altera o que já foi combinado com quem pediu antes.
 */
@Getter
@Setter
@Entity
@Table(name = "realtor_subscriptions")
public class RealtorSubscription extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(
            name = "realtor_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_realtor_subscriptions_users"))
    private User realtor;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "period_in_days", nullable = false)
    private int periodInDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SubscriptionStatus status = SubscriptionStatus.PENDING;

    @Column(name = "starts_at")
    private LocalDateTime startsAt;

    @Column(name = "ends_at")
    private LocalDateTime endsAt;

    /** Exigido pelo JPA (ver {@link User#User()}). */
    public RealtorSubscription() {
    }

    /** Põe a assinatura em vigor a partir do instante informado. */
    public void activateFrom(LocalDateTime moment) {
        status = SubscriptionStatus.ACTIVE;
        startsAt = moment;
        endsAt = moment.plusDays(periodInDays);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RealtorSubscription subscription)) {
            return false;
        }
        return id != null && id.equals(subscription.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
