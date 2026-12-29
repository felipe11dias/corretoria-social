package com.corretoria.service;

import com.corretoria.entity.PasswordResetToken;
import com.corretoria.entity.User;
import com.corretoria.event.PasswordRecoveryRequestedEvent;
import com.corretoria.exception.InvalidPasswordException;
import com.corretoria.exception.InvalidPasswordResetTokenException;
import com.corretoria.repository.PasswordResetTokenRepository;
import com.corretoria.repository.UserRepository;
import com.corretoria.util.TextUtils;
import com.corretoria.util.TokenUtils;
import com.corretoria.vo.v1.request.PasswordRecoveryRequest;
import com.corretoria.vo.v1.request.PasswordResetRequest;
import java.time.Clock;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Recuperação de senha por link enviado ao e-mail.
 *
 * <p>Separada da troca de senha do {@code UserService}: lá a pessoa está autenticada e prova que
 * sabe a senha atual; aqui ela não sabe, e a prova é o acesso ao e-mail do cadastro.
 */
@Service
public class PasswordRecoveryService {

    private static final Logger log = LoggerFactory.getLogger(PasswordRecoveryService.class);

    private static final String SUBJECT = "Corretoria — redefinição de senha";

    /** Depois do "#" o navegador não envia ao servidor: o token não vai parar em log de acesso. */
    private static final String TOKEN_FRAGMENT = "#token=";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final PasswordResetProperties passwordResetProperties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public PasswordRecoveryService(
            UserRepository userRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            MailService mailService,
            PasswordResetProperties passwordResetProperties,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.passwordResetProperties = passwordResetProperties;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    /**
     * Pede o link de redefinição.
     *
     * <p>Termina igual exista ou não a conta, sem lançar nada: responder "e-mail não cadastrado"
     * transformaria um endpoint público em consulta de quem usa a plataforma.
     */
    @Transactional(readOnly = true)
    public void requestRecovery(PasswordRecoveryRequest request) {
        userRepository.findByEmail(TextUtils.normalize(request.email()))
                .map(User::getId)
                .map(PasswordRecoveryRequestedEvent::new)
                .ifPresent(eventPublisher::publishEvent);
    }

    /** Gera o token, invalida os anteriores e envia o link. */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordRecoveryRequested(PasswordRecoveryRequestedEvent event) {
        userRepository.findById(event.userId()).ifPresent(this::sendResetLink);
    }

    /** Define a senha nova e queima o token. */
    @Transactional
    public void reset(PasswordResetRequest request) {
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenHash(TokenUtils.hash(request.token()))
                .filter(this::isUsable)
                .orElseThrow(InvalidPasswordResetTokenException::new);

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw InvalidPasswordException.confirmationDoesNotMatch();
        }

        resetToken.setUsed(true);
        resetToken.getUser().setPassword(passwordEncoder.encode(request.newPassword()));
    }

    private void sendResetLink(User user) {
        passwordResetTokenRepository.findByUserIdAndUsedFalse(user.getId())
                .forEach(previous -> previous.setUsed(true));

        String token = TokenUtils.generate();
        passwordResetTokenRepository.save(newResetToken(user, token));
        sendEmail(user, token);
    }

    private PasswordResetToken newResetToken(User user, String token) {
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(TokenUtils.hash(token));
        resetToken.setExpiresAt(LocalDateTime.now(clock)
                .plusMinutes(passwordResetProperties.expirationInMinutes()));
        return resetToken;
    }

    private void sendEmail(User user, String token) {
        try {
            mailService.send(user.getEmail(), SUBJECT, buildMessage(user, token));
        } catch (MailException exception) {
            log.warn("Falha ao enviar o link de redefinição de senha para o usuário {}",
                    user.getId(), exception);
        }
    }

    private String buildMessage(User user, String token) {
        return """
                Olá, %s.

                Para criar uma senha nova, abra o endereço abaixo. Ele vale por %d minutos e só \
                funciona uma vez.

                %s

                Se você não pediu a redefinição, ignore esta mensagem: a sua senha continua a mesma.
                """.formatted(
                user.getName(),
                passwordResetProperties.expirationInMinutes(),
                passwordResetProperties.url() + TOKEN_FRAGMENT + token);
    }

    private boolean isUsable(PasswordResetToken resetToken) {
        return !resetToken.isUsed() && !resetToken.isExpiredAt(LocalDateTime.now(clock));
    }
}
