package com.corretoria.repository;

import com.corretoria.entity.PasswordResetToken;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Valida o token de redefinição de senha pelo seu <strong>hash</strong>.
 *
 * <p>A busca é pelo hash porque é isso que o banco guarda — o valor enviado ao usuário nunca
 * é persistido.
 */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    List<PasswordResetToken> findByUserIdAndUsedFalse(Long userId);

    /** Conta também os já usados: o que se limita é o envio, não o link em aberto. */
    long countByUserIdAndExpiresAtAfter(Long userId, LocalDateTime moment);
}
