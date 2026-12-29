package com.corretoria.vo.v1.response;

import java.time.LocalDateTime;

/**
 * Perfil público do corretor. Sem e-mail nem login: o contato é a proposta.
 *
 * @param averageScore média das avaliações; zero quando não há nenhuma, ver {@code reviewCount}
 * @param followedByMe quem consulta acompanha este corretor; {@code false} para visitante
 */
public record RealtorProfileResponse(
        Long id,
        String name,
        boolean highlighted,
        double averageScore,
        long reviewCount,
        long followerCount,
        long activeListingCount,
        boolean followedByMe,
        LocalDateTime memberSince) {
}
