package com.corretoria.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Formatação de valor monetário para texto lido por pessoas.
 *
 * <p>Utilitário folha, como {@link TextUtils}. No contrato JSON o valor continua numérico: aqui
 * só passa o que vai dentro de uma mensagem.
 */
public final class MoneyUtils {

    private static final Locale BRAZIL = Locale.of("pt", "BR");
    private static final char NON_BREAKING_SPACE = '\u00A0';

    private MoneyUtils() {
        throw new AssertionError("Classe utilitária não deve ser instanciada");
    }

    /**
     * Valor em reais: {@code 134000.00} vira {@code "R$ 134.000,00"}.
     *
     * <p>O locale é fixo, e não o da JVM, para que o texto não dependa do servidor. O formatador
     * é criado a cada chamada porque {@link NumberFormat} não é seguro entre threads, e troca-se
     * o espaço não separável que ele insere por um comum, que e-mail e busca textual entendem.
     */
    public static String formatReais(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(BRAZIL)
                .format(amount)
                .replace(NON_BREAKING_SPACE, ' ');
    }
}
