package com.corretoria.vo.v1.response;

/**
 * Como pagar o que está pendente.
 *
 * @param pixKey       chave Pix de quem recebe; nula enquanto o ambiente não a configurar
 * @param receiverName nome que a pessoa deve ver no aplicativo do banco antes de confirmar
 * @param reference    texto a informar na descrição do Pix, para a conferência
 */
public record PaymentInstructionResponse(String pixKey, String receiverName, String reference) {
}
