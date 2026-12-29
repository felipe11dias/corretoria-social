package com.corretoria.vo.v1.request;

import com.corretoria.enums.ProposalStatus;

/**
 * Filtro das próprias negociações.
 *
 * @param status situação desejada; ausente traz todas
 */
public record ProposalSearchRequest(ProposalStatus status) {
}
