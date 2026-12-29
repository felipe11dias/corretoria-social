package com.corretoria.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Redefinição de senha.
 *
 * @param url                 página do frontend que recebe o token
 * @param expirationInMinutes validade do link
 * @param maxRequestsPerHour  links enviados por conta a cada hora; os pedidos além disso são ignorados
 */
@Validated
@ConfigurationProperties(prefix = "corretoria.password-reset")
public record PasswordResetProperties(

        @NotBlank(message = "O endereço da página de redefinição de senha é obrigatório")
        String url,

        @Positive(message = "A validade do link de redefinição deve ser positiva")
        long expirationInMinutes,

        @Positive(message = "O limite de pedidos de redefinição deve ser positivo")
        int maxRequestsPerHour) {
}
