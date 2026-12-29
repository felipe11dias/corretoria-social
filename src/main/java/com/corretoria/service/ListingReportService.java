package com.corretoria.service;

import com.corretoria.entity.Listing;
import com.corretoria.entity.ListingReport;
import com.corretoria.entity.User;
import com.corretoria.enums.NotificationType;
import com.corretoria.enums.ReportReason;
import com.corretoria.enums.ReportStatus;
import com.corretoria.enums.RoleName;
import com.corretoria.exception.DuplicateResourceException;
import com.corretoria.exception.ForbiddenOperationException;
import com.corretoria.exception.ResourceNotFoundException;
import com.corretoria.mapper.ListingReportMapper;
import com.corretoria.repository.ListingReportRepository;
import com.corretoria.repository.ListingRepository;
import com.corretoria.repository.UserRepository;
import com.corretoria.security.UserSecurity;
import com.corretoria.vo.shared.NotificationContent;
import com.corretoria.vo.v1.request.ListingReportCreationRequest;
import com.corretoria.vo.v1.request.ListingReportSearchRequest;
import com.corretoria.vo.v1.request.ListingReportStatusUpdateRequest;
import com.corretoria.vo.v1.response.ListingReportResponse;
import com.corretoria.vo.v1.response.OwnListingReportResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio da moderação.
 *
 * <p>É o contrapeso da publicação imediata: qualquer usuário autenticado abre uma denúncia, e
 * só o administrador a decide. A assimetria é deliberada — abrir precisa ser fácil, decidir
 * precisa ser restrito.
 *
 * <p>Nada aqui mexe no anúncio denunciado. Acolher a denúncia registra a decisão; retirar o
 * anúncio do ar continua sendo uma ação explícita do administrador sobre o anúncio, pelo
 * endpoint de situação. Separar as duas evita que um clique na fila apague o anúncio de alguém
 * por engano.
 */
@Service
public class ListingReportService {

    private final ListingReportRepository listingReportRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final ListingReportMapper listingReportMapper;
    private final NotificationService notificationService;
    private final StorageService storageService;
    private final UserSecurity userSecurity;
    private final Clock clock;

    public ListingReportService(
            ListingReportRepository listingReportRepository,
            ListingRepository listingRepository,
            UserRepository userRepository,
            ListingReportMapper listingReportMapper,
            NotificationService notificationService,
            StorageService storageService,
            UserSecurity userSecurity,
            Clock clock) {
        this.listingReportRepository = listingReportRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.listingReportMapper = listingReportMapper;
        this.notificationService = notificationService;
        this.storageService = storageService;
        this.userSecurity = userSecurity;
        this.clock = clock;
    }

    /**
     * Abre uma denúncia sobre um anúncio.
     *
     * <p>Avisa os moderadores, e não o corretor denunciado: contar a ele antes da análise daria
     * a quem agiu de má-fé o tempo de apagar o rastro.
     */
    @Transactional
    public ListingReportResponse report(
            Long listingId, ListingReportCreationRequest request, Authentication authentication) {

        User reporter = userSecurity.getAuthenticatedUser(authentication);
        Listing listing = getListingOrThrow(listingId);

        ensureReporterIsNotTheOwner(reporter, listing);
        ensureThereIsNoOpenReport(listingId, reporter);

        ListingReport report = listingReportMapper.toEntity(request);
        report.setListing(listing);
        report.setReporter(reporter);

        ListingReport created = listingReportRepository.save(report);
        notifyModerators(created);

        return toResponse(created);
    }

    /** Fila de moderação, da denúncia mais antiga para a mais nova. */
    @Transactional(readOnly = true)
    public Page<ListingReportResponse> findQueue(
            ListingReportSearchRequest request, Pageable pageable) {

        return listingReportRepository.findByStatus(request.effectiveStatus(), pageable)
                .map(this::toResponse);
    }

    /** As denúncias de quem está autenticado, com o desfecho de cada uma. */
    @Transactional(readOnly = true)
    public Page<OwnListingReportResponse> findMine(
            Authentication authentication, Pageable pageable) {

        User reporter = userSecurity.getAuthenticatedUser(authentication);
        String photoBaseUrl = storageService.baseUrl();

        return listingReportRepository.findByReporterId(reporter.getId(), pageable)
                .map(report -> listingReportMapper.toOwnResponse(report, photoBaseUrl));
    }

    /**
     * Decide a denúncia e avisa quem a abriu.
     *
     * <p>O corretor denunciado continua sem aviso. O denunciante recebe o desfecho, mas não o
     * nome de quem decidiu: a decisão é da plataforma, não de uma pessoa a ser cobrada.
     *
     * <p>Decisão é definitiva, como o desfecho de uma proposta: a mesma denúncia não volta para
     * a fila. Um problema que reaparece é uma denúncia nova, com data nova.
     */
    @Transactional
    public ListingReportResponse decide(Long id, ListingReportStatusUpdateRequest request) {
        ListingReport report = listingReportRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.listingReport(id));

        ensureReportIsOpen(report);
        ensureDecisionIsFinal(request.status());

        report.setStatus(request.status());
        report.setDecidedAt(LocalDateTime.now(clock));
        ListingReport decided = listingReportRepository.save(report);
        notifyReporter(decided);

        return toResponse(decided);
    }

    /**
     * O anúncio denunciado acumula quantas denúncias?
     *
     * <p>Vai junto da resposta porque é a pergunta seguinte de quem modera: uma reclamação
     * isolada e um padrão pedem reações diferentes.
     */
    private ListingReportResponse toResponse(ListingReport report) {
        return listingReportMapper.toResponse(
                report,
                listingReportRepository.countByListingId(report.getListing().getId()),
                storageService.baseUrl());
    }

    private void notifyModerators(ListingReport report) {
        List<User> moderators = userRepository.findByRolesName(RoleName.ROLE_ADMIN);
        NotificationContent content = buildContent(report);

        for (User moderator : moderators) {
            notificationService.notify(moderator, content);
        }
    }

    private void notifyReporter(ListingReport report) {
        notificationService.notify(report.getReporter(), NotificationContent.of(
                NotificationType.LISTING_REPORT_DECIDED, buildDecisionMessage(report))
                .withListingReportId(report.getId())
                .withListingId(report.getListing().getId())
                .withListingTitle(report.getListing().getTitle()));
    }

    private String buildDecisionMessage(ListingReport report) {
        String outcome = report.getStatus() == ReportStatus.REVIEWED
                ? "foi aceita pela moderação"
                : "foi analisada, e a moderação não encontrou problema";
        return "Sua denúncia sobre o anúncio \"%s\" %s."
                .formatted(report.getListing().getTitle(), outcome);
    }

    /** O denunciante vai identificado, como na fila: só o moderador recebe este aviso. */
    private NotificationContent buildContent(ListingReport report) {
        return NotificationContent.of(NotificationType.LISTING_REPORTED, buildMessage(report))
                .withListingReportId(report.getId())
                .withListingId(report.getListing().getId())
                .withListingTitle(report.getListing().getTitle())
                .withActorId(report.getReporter().getId())
                .withActorName(report.getReporter().getName());
    }

    private String buildMessage(ListingReport report) {
        return "Denúncia sobre o anúncio \"%s\". Motivo: %s."
                .formatted(report.getListing().getTitle(), describe(report.getReason()));
    }

    private String describe(ReportReason reason) {
        return switch (reason) {
            case MISLEADING_INFO -> "informação enganosa";
            case PROHIBITED_ITEM -> "item proibido";
            case SUSPECTED_FRAUD -> "suspeita de fraude";
            case INAPPROPRIATE_CONTENT -> "conteúdo impróprio";
            case OTHER -> "outro";
        };
    }

    private void ensureReporterIsNotTheOwner(User reporter, Listing listing) {
        if (listing.getRealtor().getId().equals(reporter.getId())) {
            throw ForbiddenOperationException.cannotReportOwnListing();
        }
    }

    private void ensureThereIsNoOpenReport(Long listingId, User reporter) {
        boolean alreadyReported = listingReportRepository
                .existsByListingIdAndReporterIdAndStatus(
                        listingId, reporter.getId(), ReportStatus.OPEN);

        if (alreadyReported) {
            throw DuplicateResourceException.openListingReport(listingId);
        }
    }

    private void ensureReportIsOpen(ListingReport report) {
        if (report.getStatus() != ReportStatus.OPEN) {
            throw ForbiddenOperationException.reportAlreadyDecided();
        }
    }

    private void ensureDecisionIsFinal(ReportStatus status) {
        if (status == ReportStatus.OPEN) {
            throw ForbiddenOperationException.reportDecisionMustBeFinal();
        }
    }

    private Listing getListingOrThrow(Long id) {
        return listingRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.listing(id));
    }
}
