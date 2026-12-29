package com.corretoria.vo.v1.request;

import com.corretoria.enums.SupporterPeriod;

/** Recorte de tempo da página de apoiadores. */
public record SupporterSearchRequest(SupporterPeriod period) {

    /** Sem filtro explícito, o ranking é o do mês: quem chega agora também aparece. */
    public SupporterPeriod effectivePeriod() {
        return period == null ? SupporterPeriod.MONTH : period;
    }
}
