package com.corretoria.mapper;

import com.corretoria.entity.User;
import com.corretoria.vo.v1.response.RealtorSummaryResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * Resumo do corretor, com o destaque pago resolvido no instante da leitura.
 *
 * <p>Escrito à mão, e não gerado pelo MapStruct, porque "está em destaque" depende do relógio.
 * Os demais mapeadores o reaproveitam por {@code uses}, para que a regra more em um lugar só.
 */
@Component
public class RealtorSummaryMapper {

    private final Clock clock;

    public RealtorSummaryMapper(Clock clock) {
        this.clock = clock;
    }

    public RealtorSummaryResponse toRealtorSummary(User realtor) {
        if (realtor == null) {
            return null;
        }
        return new RealtorSummaryResponse(
                realtor.getId(),
                realtor.getName(),
                realtor.isHighlightedAt(LocalDateTime.now(clock)));
    }
}
