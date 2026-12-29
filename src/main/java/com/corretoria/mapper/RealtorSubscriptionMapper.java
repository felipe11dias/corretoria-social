package com.corretoria.mapper;

import com.corretoria.entity.RealtorSubscription;
import com.corretoria.vo.v1.response.PaymentInstructionResponse;
import com.corretoria.vo.v1.response.RealtorSubscriptionResponse;
import org.mapstruct.Mapper;

/** Tradução da assinatura. Não há entrada: o pedido não traz corpo, o plano é da plataforma. */
@Mapper(uses = RealtorSummaryMapper.class)
public interface RealtorSubscriptionMapper {

    RealtorSubscriptionResponse toResponse(
            RealtorSubscription subscription, PaymentInstructionResponse paymentInstruction);
}
