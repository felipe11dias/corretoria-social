package com.corretoria.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyUtilsTest {

    @Nested
    @DisplayName("formatReais")
    class FormatReais {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "134000.00  | R$ 134.000,00",
                "1234567.89 | R$ 1.234.567,89",
                "950        | R$ 950,00"
        })
        @DisplayName("formatReais - valor - separadores brasileiros e espaço comum")
        void shouldFormatWithBrazilianSeparators(BigDecimal amount, String expected) {
            assertThat(MoneyUtils.formatReais(amount)).isEqualTo(expected);
        }

        @Test
        @DisplayName("formatReais - JVM em outro locale - mantém o formato brasileiro")
        void shouldIgnoreDefaultLocale() {
            Locale original = Locale.getDefault();
            try {
                Locale.setDefault(Locale.US);
                assertThat(MoneyUtils.formatReais(new BigDecimal("134000")))
                        .isEqualTo("R$ 134.000,00");
            } finally {
                Locale.setDefault(original);
            }
        }
    }
}
