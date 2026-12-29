package com.corretoria.service;

import com.corretoria.util.ObjectUtils;
import com.corretoria.vo.v1.response.PaymentInstructionResponse;
import org.springframework.stereotype.Service;

/**
 * Instrução de pagamento do que está pendente.
 *
 * <p>A plataforma não processa pagamento: informa a chave Pix e uma referência, e o
 * administrador confere o recebimento. Trocar isso por um provedor é trocar esta classe e quem
 * chama a confirmação.
 */
@Service
public class PaymentInstructionService {

    private static final String DONATION_PREFIX = "DOACAO-";
    private static final String SUBSCRIPTION_PREFIX = "PLANO-";

    private final PaymentProperties paymentProperties;

    public PaymentInstructionService(PaymentProperties paymentProperties) {
        this.paymentProperties = paymentProperties;
    }

    public PaymentInstructionResponse forDonation(Long donationId) {
        return withReference(DONATION_PREFIX + donationId);
    }

    public PaymentInstructionResponse forSubscription(Long subscriptionId) {
        return withReference(SUBSCRIPTION_PREFIX + subscriptionId);
    }

    private PaymentInstructionResponse withReference(String reference) {
        return new PaymentInstructionResponse(
                nullIfBlank(paymentProperties.pixKey()),
                nullIfBlank(paymentProperties.receiverName()),
                reference);
    }

    private String nullIfBlank(String value) {
        return ObjectUtils.isBlank(value) ? null : value;
    }
}
