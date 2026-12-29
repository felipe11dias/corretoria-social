package com.corretoria.service;

import com.corretoria.entity.User;
import com.corretoria.repository.UserRepository;
import com.corretoria.security.AuthenticatedUser;
import com.corretoria.security.JwtService;
import com.corretoria.util.TextUtils;
import com.corretoria.vo.v1.request.LoginRequest;
import com.corretoria.vo.v1.response.AuthResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Valida credenciais e emite o token.
 *
 * <p>Separada do {@code UserService} de propósito: cadastro e política de autenticação mudam
 * por razões diferentes. Fundi-las porque "é tudo usuário" violaria a responsabilidade única.
 *
 * <p>A comparação senha × hash não acontece aqui — é delegada ao {@code AuthenticationManager},
 * que usa o {@code PasswordEncoder} configurado. Este serviço nunca vê a senha em texto plano
 * além do que recebe para repassar, e nunca a registra em log.
 */
@Service
public class AuthenticationService {

    private static final String EMAIL_SIGN = "@";

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public AuthenticationService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserRepository userRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    /**
     * Autentica e devolve o token.
     *
     * <p>Credencial inválida sobe como {@code AuthenticationException} e vira {@code 401}
     * padronizado no handler global — este serviço não conhece código de status.
     */
    public AuthResponse authenticate(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        resolveLogin(request.login()), request.password()));

        String token = issueToken((AuthenticatedUser) authentication.getPrincipal());

        return AuthResponse.bearer(token, jwtService.expiration());
    }

    private String issueToken(AuthenticatedUser user) {
        return jwtService.generateToken(user.getUsername(), user.getTokenVersion());
    }

    /**
     * Login correspondente ao que foi digitado, que pode ser o e-mail.
     *
     * <p>A tradução acontece só aqui, e não no {@code CustomUserDetailsService}: ele também
     * resolve o dono do token a cada requisição, e ali o texto é sempre um login. E-mail sem
     * cadastro segue adiante como veio e falha como qualquer credencial errada.
     */
    private String resolveLogin(String typed) {
        if (!typed.contains(EMAIL_SIGN)) {
            return typed;
        }
        return userRepository.findByEmail(TextUtils.normalize(typed))
                .map(User::getLogin)
                .orElse(typed);
    }
}
