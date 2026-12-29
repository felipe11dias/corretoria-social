package com.corretoria.vo.v1.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Senha nova, definida com o token recebido por e-mail.
 *
 * <p>Não pede a senha atual, ao contrário da {@link PasswordChangeRequest}: quem chega aqui é
 * justamente quem a esqueceu, e a prova de identidade é o acesso ao e-mail.
 */
public record PasswordResetRequest(

        @NotBlank(message = "O token de redefinição é obrigatório")
        String token,

        @NotBlank(message = "A nova senha é obrigatória")
        @Size(min = 8, max = 72, message = "A nova senha deve ter entre 8 e 72 caracteres")
        String newPassword,

        @NotBlank(message = "A confirmação da nova senha é obrigatória")
        String confirmPassword) {
}
