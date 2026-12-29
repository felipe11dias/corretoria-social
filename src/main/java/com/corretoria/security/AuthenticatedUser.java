package com.corretoria.security;

import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

/**
 * Usuário autenticado, com a versão dos tokens lida <strong>junto com a senha</strong>.
 *
 * <p>Reler a versão depois da autenticação abriria uma brecha: um login com a senha antiga,
 * simultâneo à troca, sairia com um token já da versão nova.
 */
public class AuthenticatedUser extends User {

    private static final long serialVersionUID = 1L;

    private final int tokenVersion;

    public AuthenticatedUser(
            String login,
            String passwordHash,
            Collection<? extends GrantedAuthority> authorities,
            int tokenVersion) {
        super(login, passwordHash, authorities);
        this.tokenVersion = tokenVersion;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }
}
