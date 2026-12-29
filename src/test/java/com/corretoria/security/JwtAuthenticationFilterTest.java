package com.corretoria.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.corretoria.entity.User;
import com.corretoria.repository.UserRepository;
import jakarta.servlet.FilterChain;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    private static final String LOGIN = "corretor.demo";
    private static final String TOKEN = "token-assinado";

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void createFilter() {
        filter = new JwtAuthenticationFilter(
                jwtService, new CustomUserDetailsService(userRepository));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static User aUser() {
        User user = new User();
        user.setLogin(LOGIN);
        user.setPassword("hash");
        return user;
    }

    private Authentication authenticationAfterFilterWith(int tokenVersion) throws Exception {
        given(jwtService.extractIdentity(TOKEN))
                .willReturn(Optional.of(new TokenIdentity(LOGIN, tokenVersion)));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        then(filterChain).should().doFilter(request, response);
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    @DisplayName("doFilter - versão vigente - autentica")
    void shouldAuthenticateCurrentVersion() throws Exception {
        given(userRepository.findByLogin(LOGIN)).willReturn(Optional.of(aUser()));

        assertThat(authenticationAfterFilterWith(0).getName()).isEqualTo(LOGIN);
    }

    @Test
    @DisplayName("doFilter - token anterior à troca de senha - segue sem autenticar")
    void shouldNotAuthenticateTokenIssuedBeforePasswordChange() throws Exception {
        User user = aUser();
        user.changePassword("hash-novo");
        given(userRepository.findByLogin(LOGIN)).willReturn(Optional.of(user));

        assertThat(authenticationAfterFilterWith(0)).isNull();
    }

    @Test
    @DisplayName("doFilter - usuário excluído - segue sem autenticar")
    void shouldNotAuthenticateDeletedUser() throws Exception {
        given(userRepository.findByLogin(LOGIN)).willReturn(Optional.empty());

        assertThat(authenticationAfterFilterWith(0)).isNull();
    }
}
