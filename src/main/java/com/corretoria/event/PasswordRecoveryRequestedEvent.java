package com.corretoria.event;

/**
 * Alguém pediu o link de redefinição de senha de uma conta existente.
 *
 * <p>O link é gerado e enviado em outra thread por segurança, não só por desempenho: se a
 * requisição esperasse o e-mail sair, o tempo de resposta denunciaria quais contas existem.
 *
 * @param userId identificador do dono da conta
 */
public record PasswordRecoveryRequestedEvent(Long userId) {
}
