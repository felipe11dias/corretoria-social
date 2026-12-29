package com.corretoria.vo.v1.response;

/**
 * Situação de quem consulta em relação à avaliação de um corretor.
 *
 * @param eligible pode avaliar agora: é cliente e já negociou com ele
 * @param review   avaliação já feita; nula se ainda não houver
 */
public record OwnReviewResponse(boolean eligible, ReviewResponse review) {
}
