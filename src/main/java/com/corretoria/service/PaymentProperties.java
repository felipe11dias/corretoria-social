package com.corretoria.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Para onde vai o dinheiro de doações e assinaturas.
 *
 * <p>Os dois campos podem ficar vazios: sem chave configurada, a plataforma registra o pedido e
 * a resposta diz que não há instrução, em vez de a aplicação deixar de subir.
 */
@ConfigurationProperties(prefix = "corretoria.payment")
public record PaymentProperties(String pixKey, String receiverName) {
}
