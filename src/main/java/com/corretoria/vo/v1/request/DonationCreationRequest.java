package com.corretoria.vo.v1.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Registro de uma doação. O doador vem do token.
 *
 * @param publiclyVisible aceita aparecer na lista de apoiadores, com nome e valor. Ausente vale
 *                        {@code false}: ninguém vira público por omissão
 */
public record DonationCreationRequest(

        @NotNull(message = "O valor da doação é obrigatório")
        @DecimalMin(value = "1.00", message = "A doação mínima é de R$ 1,00")
        @Digits(integer = 8, fraction = 2,
                message = "O valor da doação deve ter no máximo 8 dígitos e 2 casas decimais")
        BigDecimal amount,

        boolean publiclyVisible) {
}
