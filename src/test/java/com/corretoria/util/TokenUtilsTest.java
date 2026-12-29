package com.corretoria.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TokenUtilsTest {

    @Test
    @DisplayName("generate - duas chamadas - tokens diferentes e seguros para URL")
    void shouldGenerateDistinctUrlSafeTokens() {
        String first = TokenUtils.generate();

        assertThat(first).matches("[A-Za-z0-9_-]{43}").isNotEqualTo(TokenUtils.generate());
    }

    @Test
    @DisplayName("hash - mesmo token - mesmo resumo SHA-256 em hexadecimal")
    void shouldHashDeterministically() {
        assertThat(TokenUtils.hash("abc")).isEqualTo(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
