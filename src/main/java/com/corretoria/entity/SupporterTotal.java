package com.corretoria.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Soma das doações confirmadas e públicas de uma pessoa.
 *
 * <p>É leitura agregada, não tabela: o repository a constrói na própria consulta.
 */
public record SupporterTotal(
        String name, BigDecimal totalAmount, long donationCount, LocalDateTime lastDonationAt) {
}
