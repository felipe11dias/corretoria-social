package com.corretoria.service;

import com.corretoria.entity.SupporterTotal;
import com.corretoria.enums.SupporterPeriod;
import com.corretoria.mapper.DonationMapper;
import com.corretoria.repository.DonationRepository;
import com.corretoria.vo.v1.request.SupporterSearchRequest;
import com.corretoria.vo.v1.response.SupporterResponse;
import com.corretoria.vo.v1.response.SupporterSummaryResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Página pública de apoiadores.
 *
 * <p>É só leitura sobre doações confirmadas. Separada do {@link DonationService} porque muda por
 * outro motivo: lá, a conferência do dinheiro; aqui, o que se mostra ao público.
 */
@Service
public class SupporterService {

    /** Anterior a qualquer doação possível: "desde sempre" sem precisar de critério nulo. */
    private static final LocalDateTime BEGINNING = LocalDate.EPOCH.atStartOfDay();

    private final DonationRepository donationRepository;
    private final DonationMapper donationMapper;
    private final Clock clock;

    public SupporterService(
            DonationRepository donationRepository, DonationMapper donationMapper, Clock clock) {
        this.donationRepository = donationRepository;
        this.donationMapper = donationMapper;
        this.clock = clock;
    }

    /**
     * Ranking do período, de quem somou mais para quem somou menos.
     *
     * <p>A ordenação pedida pelo cliente é descartada: a colocação vem da posição na página, e
     * reordenar por nome faria o primeiro da letra A aparecer como primeiro lugar.
     */
    @Transactional(readOnly = true)
    public Page<SupporterResponse> findRanking(SupporterSearchRequest request, Pageable pageable) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        Page<SupporterTotal> totals = donationRepository.findSupportersSince(
                startOf(request.effectivePeriod()), unsorted);

        return new PageImpl<>(
                withPositions(totals.getContent(), unsorted.getOffset()),
                unsorted,
                totals.getTotalElements());
    }

    @Transactional(readOnly = true)
    public SupporterSummaryResponse summarize(SupporterSearchRequest request) {
        SupporterPeriod period = request.effectivePeriod();
        LocalDateTime since = startOf(period);

        return new SupporterSummaryResponse(
                period,
                donationRepository.sumConfirmedSince(since),
                donationRepository.countDonorsSince(since));
    }

    private List<SupporterResponse> withPositions(List<SupporterTotal> totals, long offset) {
        return IntStream.range(0, totals.size())
                .mapToObj(index -> donationMapper.toSupporter(totals.get(index), offset + index + 1))
                .toList();
    }

    private LocalDateTime startOf(SupporterPeriod period) {
        LocalDate today = LocalDate.now(clock);
        return switch (period) {
            case MONTH -> today.withDayOfMonth(1).atStartOfDay();
            case YEAR -> today.withDayOfYear(1).atStartOfDay();
            case ALL -> BEGINNING;
        };
    }
}
