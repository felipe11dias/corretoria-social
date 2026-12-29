package com.corretoria.mapper;

import com.corretoria.entity.Donation;
import com.corretoria.entity.SupporterTotal;
import com.corretoria.entity.User;
import com.corretoria.vo.v1.request.DonationCreationRequest;
import com.corretoria.vo.v1.response.DonationResponse;
import com.corretoria.vo.v1.response.PaymentInstructionResponse;
import com.corretoria.vo.v1.response.SupporterResponse;
import com.corretoria.vo.v1.response.UserSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Tradução da doação. Doador e situação ficam de fora: vêm do token e da conferência. */
@Mapper
public interface DonationMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "donor", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "confirmedAt", ignore = true)
    Donation toEntity(DonationCreationRequest request);

    DonationResponse toResponse(Donation donation, PaymentInstructionResponse paymentInstruction);

    SupporterResponse toSupporter(SupporterTotal total, long position);

    UserSummaryResponse toUserSummary(User user);
}
