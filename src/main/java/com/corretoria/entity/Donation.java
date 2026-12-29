package com.corretoria.entity;

import com.corretoria.enums.DonationStatus;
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
 * Doação a quem mantém a plataforma.
 *
 * <p>Não compra nada: doar não dá destaque, prioridade nem papel. Quem quer destaque assina
 * ({@link RealtorSubscription}); misturar os dois faria da doação uma venda disfarçada.
 */
@Getter
@Setter
@Entity
@Table(name = "donations")
public class Donation extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** Nulo depois que a pessoa exclui a conta: o valor recebido permanece no total. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donor_id", foreignKey = @ForeignKey(name = "fk_donations_users"))
    private User donor;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** O doador aceitou aparecer, com nome e valor, na lista de apoiadores. */
    @Column(name = "publicly_visible", nullable = false)
    private boolean publiclyVisible;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DonationStatus status = DonationStatus.PENDING;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    /** Exigido pelo JPA e pelo MapStruct (ver {@link User#User()}). */
    public Donation() {
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Donation donation)) {
            return false;
        }
        return id != null && id.equals(donation.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
