package com.corretoria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.corretoria.entity.SupporterTotal;
import com.corretoria.enums.SupporterPeriod;
import com.corretoria.mapper.DonationMapper;
import com.corretoria.repository.DonationRepository;
import com.corretoria.vo.v1.request.SupporterSearchRequest;
import com.corretoria.vo.v1.response.SupporterResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class SupporterServiceTest {

    @Mock
    private DonationRepository donationRepository;

    @Spy
    private DonationMapper donationMapper = Mappers.getMapper(DonationMapper.class);

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC);

    @InjectMocks
    private SupporterService supporterService;

    @Test
    @DisplayName("findRanking - segunda página pedida por nome - continua a colocação e ignora a ordem")
    void shouldContinuePositionsAndIgnoreSort() {
        given(donationRepository.findSupportersSince(any(), any())).willReturn(new PageImpl<>(
                List.of(new SupporterTotal("Ana", new BigDecimal("80.00"), 2, null),
                        new SupporterTotal("Bruno", new BigDecimal("40.00"), 1, null)),
                PageRequest.of(1, 10), 12));

        Page<SupporterResponse> page = supporterService.findRanking(
                new SupporterSearchRequest(null), PageRequest.of(1, 10, Sort.by("name")));

        assertThat(page.getContent()).extracting(SupporterResponse::position)
                .containsExactly(11L, 12L);
        assertThat(page.getTotalElements()).isEqualTo(12);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        then(donationRepository).should().findSupportersSince(any(), pageable.capture());
        assertThat(pageable.getValue().getSort().isSorted()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            ", 2026-12-01T00:00",
            "MONTH, 2026-12-01T00:00",
            "YEAR, 2026-01-01T00:00",
            "ALL, 1970-01-01T00:00"
    })
    @DisplayName("summarize - cada período - soma a partir do início dele; sem período, o mês")
    void shouldSumFromTheStartOfThePeriod(SupporterPeriod period, LocalDateTime since) {
        given(donationRepository.sumConfirmedSince(eq(since))).willReturn(new BigDecimal("120.00"));
        given(donationRepository.countDonorsSince(eq(since))).willReturn(3L);

        var summary = supporterService.summarize(new SupporterSearchRequest(period));

        assertThat(summary.totalAmount()).isEqualByComparingTo("120.00");
        assertThat(summary.supporterCount()).isEqualTo(3);
    }
}
