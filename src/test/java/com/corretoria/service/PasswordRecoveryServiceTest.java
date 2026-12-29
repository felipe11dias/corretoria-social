package com.corretoria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.corretoria.entity.PasswordResetToken;
import com.corretoria.entity.User;
import com.corretoria.event.PasswordRecoveryRequestedEvent;
import com.corretoria.exception.InvalidPasswordException;
import com.corretoria.exception.InvalidPasswordResetTokenException;
import com.corretoria.repository.PasswordResetTokenRepository;
import com.corretoria.repository.UserRepository;
import com.corretoria.util.TokenUtils;
import com.corretoria.vo.v1.request.PasswordRecoveryRequest;
import com.corretoria.vo.v1.request.PasswordResetRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class PasswordRecoveryServiceTest {

    private static final Long USER_ID = 5L;
    private static final int MAX_REQUESTS = 3;
    private static final String EMAIL = "marina@exemplo.com";
    private static final String TOKEN = "token-recebido-por-email";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 29, 10, 0);

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private MailService mailService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PasswordRecoveryService passwordRecoveryService;

    @BeforeEach
    void createService() {
        passwordRecoveryService = new PasswordRecoveryService(
                userRepository, passwordResetTokenRepository, passwordEncoder, mailService,
                new PasswordResetProperties("http://localhost:5173/redefinir-senha", 30, MAX_REQUESTS),
                eventPublisher,
                Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC));
    }

    private static User aUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setName("Marina Alves");
        user.setEmail(EMAIL);
        user.setPassword("hash-antigo");
        return user;
    }

    private static PasswordResetToken aToken(User user, LocalDateTime expiresAt, boolean used) {
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setExpiresAt(expiresAt);
        token.setUsed(used);
        return token;
    }

    @Nested
    @DisplayName("requestRecovery")
    class RequestRecovery {

        @Test
        @DisplayName("requestRecovery - e-mail cadastrado - publica o pedido só com o id")
        void shouldPublishEventForKnownEmail() {
            given(userRepository.findByEmail(EMAIL)).willReturn(Optional.of(aUser()));

            passwordRecoveryService.requestRecovery(
                    new PasswordRecoveryRequest("Marina@Exemplo.com"));

            then(eventPublisher).should()
                    .publishEvent(new PasswordRecoveryRequestedEvent(USER_ID));
        }

        @Test
        @DisplayName("requestRecovery - e-mail sem cadastro - termina igual, sem erro")
        void shouldNotRevealUnknownEmail() {
            given(userRepository.findByEmail(EMAIL)).willReturn(Optional.empty());

            passwordRecoveryService.requestRecovery(new PasswordRecoveryRequest(EMAIL));

            then(eventPublisher).shouldHaveNoInteractions();
        }
    }

    @Test
    @DisplayName("onPasswordRecoveryRequested - conta existente - guarda só o hash e invalida os anteriores")
    void shouldStoreHashAndInvalidatePrevious() {
        User user = aUser();
        PasswordResetToken previous = aToken(user, NOW.plusMinutes(10), false);
        given(userRepository.findByIdForUpdate(USER_ID)).willReturn(Optional.of(user));
        given(passwordResetTokenRepository.findByUserIdAndUsedFalse(USER_ID))
                .willReturn(List.of(previous));

        passwordRecoveryService.onPasswordRecoveryRequested(
                new PasswordRecoveryRequestedEvent(USER_ID));

        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        then(passwordResetTokenRepository).should().save(saved.capture());
        then(mailService).should().send(eq(EMAIL), any(), body.capture());
        String token = body.getValue().split("#token=")[1].split("\\s")[0];

        assertThat(previous.isUsed()).isTrue();
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(NOW.plusMinutes(30));
        assertThat(saved.getValue().getTokenHash())
                .isEqualTo(TokenUtils.hash(token))
                .isNotEqualTo(token);
    }

    @Nested
    @DisplayName("limite de pedidos")
    class RequestLimit {

        private void givenRecentRequests(long recentRequests) {
            given(userRepository.findByIdForUpdate(USER_ID)).willReturn(Optional.of(aUser()));
            // Link de 30 min emitido há menos de 1 h vence depois de 30 min atrás.
            given(passwordResetTokenRepository
                    .countByUserIdAndExpiresAtAfter(USER_ID, NOW.minusMinutes(30)))
                    .willReturn(recentRequests);
        }

        @Test
        @DisplayName("onPasswordRecoveryRequested - último pedido dentro do limite - envia o link")
        void shouldSendLastAllowedLink() {
            givenRecentRequests(MAX_REQUESTS - 1);

            passwordRecoveryService.onPasswordRecoveryRequested(
                    new PasswordRecoveryRequestedEvent(USER_ID));

            then(mailService).should().send(eq(EMAIL), any(), any());
        }

        @Test
        @DisplayName("onPasswordRecoveryRequested - limite atingido - não envia e preserva o último link")
        void shouldIgnoreRequestAboveLimit() {
            givenRecentRequests(MAX_REQUESTS);

            passwordRecoveryService.onPasswordRecoveryRequested(
                    new PasswordRecoveryRequestedEvent(USER_ID));

            then(mailService).shouldHaveNoInteractions();
            then(passwordResetTokenRepository).should(never()).findByUserIdAndUsedFalse(any());
            then(passwordResetTokenRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("reset")
    class Reset {

        private void givenStored(PasswordResetToken token) {
            given(passwordResetTokenRepository.findByTokenHash(TokenUtils.hash(TOKEN)))
                    .willReturn(Optional.of(token));
        }

        @Test
        @DisplayName("reset - token válido - troca a senha e queima o token")
        void shouldChangePasswordOnce() {
            User user = aUser();
            PasswordResetToken token = aToken(user, NOW.plusMinutes(1), false);
            givenStored(token);
            given(passwordEncoder.encode("senha-nova-1")).willReturn("hash-novo");

            passwordRecoveryService.reset(
                    new PasswordResetRequest(TOKEN, "senha-nova-1", "senha-nova-1"));

            assertThat(user.getPassword()).isEqualTo("hash-novo");
            assertThat(user.getTokenVersion()).isEqualTo(1);
            assertThat(token.isUsed()).isTrue();
        }

        @Test
        @DisplayName("reset - token vencido - lança InvalidPasswordResetTokenException")
        void shouldRejectExpiredToken() {
            givenStored(aToken(aUser(), NOW.minusSeconds(1), false));

            assertThatThrownBy(() -> passwordRecoveryService.reset(
                    new PasswordResetRequest(TOKEN, "senha-nova-1", "senha-nova-1")))
                    .isInstanceOf(InvalidPasswordResetTokenException.class);

            then(passwordEncoder).should(never()).encode(any());
        }

        @Test
        @DisplayName("reset - token já usado - lança InvalidPasswordResetTokenException")
        void shouldRejectUsedToken() {
            givenStored(aToken(aUser(), NOW.plusMinutes(10), true));

            assertThatThrownBy(() -> passwordRecoveryService.reset(
                    new PasswordResetRequest(TOKEN, "senha-nova-1", "senha-nova-1")))
                    .isInstanceOf(InvalidPasswordResetTokenException.class);
        }

        @Test
        @DisplayName("reset - confirmação divergente - lança InvalidPasswordException e preserva o token")
        void shouldKeepTokenWhenConfirmationDiffers() {
            PasswordResetToken token = aToken(aUser(), NOW.plusMinutes(10), false);
            givenStored(token);

            assertThatThrownBy(() -> passwordRecoveryService.reset(
                    new PasswordResetRequest(TOKEN, "senha-nova-1", "senha-nova-2")))
                    .isInstanceOf(InvalidPasswordException.class);

            assertThat(token.isUsed()).isFalse();
            assertThat(token.getUser().getTokenVersion()).isZero();
        }
    }
}
