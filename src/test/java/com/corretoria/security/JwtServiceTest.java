package com.corretoria.security;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "segredo-de-teste-com-mais-de-256-bits-de-tamanho";
    private static final String OTHER_SECRET = "outro-segredo-de-teste-com-mais-de-256-bits!!";
    private static final long EXPIRATION_MILLIS = 3_600_000L;
    private static final Instant NOW = Instant.parse("2026-07-25T10:00:00Z");
    private static final String LOGIN = "corretor.demo";
    private static final int VERSION = 2;

    private final JwtService jwtService = jwtServiceAt(NOW, SECRET);

    private static JwtService jwtServiceAt(Instant instant, String secret) {
        return new JwtService(
                new JwtProperties(secret, EXPIRATION_MILLIS),
                Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Nested
    @DisplayName("emissao")
    class Emissao {

        @Test
        @DisplayName("generateToken - login válido - token pode ser lido de volta")
        void shouldRoundTripLogin() {
            String token = jwtService.generateToken(LOGIN, VERSION);

            assertThat(jwtService.extractIdentity(token)).contains(new TokenIdentity(LOGIN, VERSION));
        }

        @Test
        @DisplayName("generateToken - dois logins - tokens diferentes")
        void shouldIssueDistinctTokens() {
            assertThat(jwtService.generateToken(LOGIN, VERSION))
                    .isNotEqualTo(jwtService.generateToken("cliente.demo", VERSION));
        }

        @Test
        @DisplayName("expiration - devolve a validade configurada")
        void shouldExposeConfiguredExpiration() {
            assertThat(jwtService.expiration()).isEqualTo(EXPIRATION_MILLIS);
        }

        @Test
        @DisplayName("generateToken - segredo longo - assina em HS256, não no algoritmo derivado do tamanho")
        void shouldAlwaysSignWithHs256() {
            // O segredo deste teste tem mais de 48 bytes. Se o algoritmo fosse derivado do
            // tamanho da chave, sairia HS384 aqui e HS256 num ambiente com segredo menor.
            String header = jwtService.generateToken(LOGIN, VERSION).split("\\.")[0];
            String decodedHeader =
                    new String(Base64.getUrlDecoder().decode(header), StandardCharsets.UTF_8);

            assertThat(decodedHeader).contains("\"alg\":\"HS256\"");
        }
    }

    @Nested
    @DisplayName("validacao")
    class Validacao {

        @Test
        @DisplayName("extractIdentity - token expirado - vazio")
        void shouldRejectExpiredToken() {
            String token = jwtService.generateToken(LOGIN, VERSION);

            // Um milissegundo depois de expirar.
            JwtService afterExpiration =
                    jwtServiceAt(NOW.plusMillis(EXPIRATION_MILLIS + 1), SECRET);

            assertThat(afterExpiration.extractIdentity(token)).isEmpty();
        }

        @Test
        @DisplayName("extractIdentity - token ainda válido - devolve login e versão")
        void shouldAcceptTokenBeforeExpiration() {
            String token = jwtService.generateToken(LOGIN, VERSION);

            JwtService beforeExpiration =
                    jwtServiceAt(NOW.plusMillis(EXPIRATION_MILLIS - 1), SECRET);

            assertThat(beforeExpiration.extractIdentity(token)).contains(new TokenIdentity(LOGIN, VERSION));
        }

        @Test
        @DisplayName("extractIdentity - token assinado com outra chave - vazio")
        void shouldRejectTokenSignedWithAnotherKey() {
            // Impede que alguém emita o próprio token e seja aceito como usuário legítimo.
            String foreignToken = jwtServiceAt(NOW, OTHER_SECRET).generateToken("admin.demo", VERSION);

            assertThat(jwtService.extractIdentity(foreignToken)).isEmpty();
        }

        @Test
        @DisplayName("extractIdentity - assinatura adulterada - vazio")
        void shouldRejectTamperedToken() {
            String token = jwtService.generateToken(LOGIN, VERSION);
            String tampered = token.substring(0, token.length() - 2) + "xy";

            assertThat(jwtService.extractIdentity(tampered)).isEmpty();
        }

        @Test
        @DisplayName("extractIdentity - token anterior à versão - vale como versão inicial")
        void shouldReadTokenWithoutVersion() {
            String legacyToken = Jwts.builder()
                    .subject(LOGIN)
                    .expiration(Date.from(NOW.plusMillis(EXPIRATION_MILLIS)))
                    .signWith(new SecretKeySpec(
                            SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"), Jwts.SIG.HS256)
                    .compact();

            assertThat(jwtService.extractIdentity(legacyToken)).contains(new TokenIdentity(LOGIN, 0));
        }

        @Test
        @DisplayName("extractIdentity - texto malformado ou vazio - vazio, sem lançar")
        void shouldRejectMalformedToken() {
            assertThat(jwtService.extractIdentity("nao-e-um-jwt")).isEmpty();
            assertThat(jwtService.extractIdentity("")).isEmpty();
        }
    }
}
