package com.corretoria.exception;

/**
 * Link de redefinição de senha que não serve mais.
 *
 * <p>Inexistente, usado e vencido dão a mesma mensagem: para quem está na tela a saída é a
 * mesma, pedir outro link, e distinguir os casos só ajudaria quem estivesse adivinhando.
 */
public class InvalidPasswordResetTokenException extends RuntimeException {

    public InvalidPasswordResetTokenException() {
        super("O link de redefinição de senha é inválido ou expirou. Peça um novo");
    }
}
