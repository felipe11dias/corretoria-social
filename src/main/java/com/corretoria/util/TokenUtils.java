package com.corretoria.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Token aleatório de uso único e o resumo dele que vai para o banco. */
public final class TokenUtils {

    private static final int TOKEN_LENGTH_IN_BYTES = 32;
    private static final String HASH_ALGORITHM = "SHA-256";
    private static final SecureRandom RANDOM = new SecureRandom();

    private TokenUtils() {
        throw new AssertionError("Classe utilitária não deve ser instanciada");
    }

    /** Token de 256 bits, em alfabeto que cabe em URL sem escape. */
    public static String generate() {
        byte[] bytes = new byte[TOKEN_LENGTH_IN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Resumo do token.
     *
     * <p>SHA-256 sem sal basta aqui, ao contrário da senha: o token já é aleatório e longo, então
     * não há dicionário que o alcance, e a busca por igualdade precisa de um resumo estável.
     */
    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance(HASH_ALGORITHM)
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 é obrigatório em toda JVM", exception);
        }
    }
}
