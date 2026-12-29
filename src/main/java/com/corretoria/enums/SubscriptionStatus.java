package com.corretoria.enums;

/**
 * Situação da assinatura do corretor.
 *
 * <p>Não há {@code EXPIRED}: uma assinatura vencida continua {@code ACTIVE} com o fim no
 * passado. Um estado próprio exigiria uma rotina agendada só para escrever o que a data já diz.
 */
public enum SubscriptionStatus {

    PENDING,
    ACTIVE,
    CANCELED
}
