package com.corretoria.security;

/**
 * O que um JWT com assinatura válida afirma sobre o seu portador.
 *
 * @param login   login do usuário
 * @param version versão dos tokens do usuário no momento da emissão
 */
public record TokenIdentity(String login, int version) {
}
