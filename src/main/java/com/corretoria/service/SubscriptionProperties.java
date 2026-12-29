package com.corretoria.service;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Plano em vigor. Mudar aqui vale para os próximos pedidos, nunca para os já feitos. */
@Validated
@ConfigurationProperties(prefix = "corretoria.subscription")
public record SubscriptionProperties(

        @NotNull(message = "O preço da assinatura é obrigatório")
        @DecimalMin(value = "0.01", message = "O preço da assinatura deve ser maior que zero")
        BigDecimal price,

        @Positive(message = "O período da assinatura deve ser positivo")
        int periodInDays) {
}
