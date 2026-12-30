package com.corretoria.controller;

import com.corretoria.service.DonationService;
import com.corretoria.vo.v1.request.DonationCreationRequest;
import com.corretoria.vo.v1.request.DonationSearchRequest;
import com.corretoria.vo.v1.request.DonationStatusUpdateRequest;
import com.corretoria.vo.v1.response.DonationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Doações a quem mantém a plataforma.
 *
 * <p>Exige conta, e não aceita doação de visitante: é o que permite avisar da confirmação e
 * somar no ranking o que a mesma pessoa doou em datas diferentes.
 */
@RestController
@RequestMapping("/api/v1/donations")
@Tag(name = "Doações", description = "Apoio financeiro a quem mantém a plataforma")
public class DonationController {

    /** Ver {@code UserController.BEARER_AUTH}. */
    private static final String BEARER_AUTH = "bearerAuth";

    private static final String AUTHENTICATED = "isAuthenticated()";

    private static final String ADMIN_ONLY = "hasRole('ADMIN')";

    private static final String DONOR_OR_ADMIN =
            "hasRole('ADMIN') or @donationSecurity.isDonor(#id, authentication)";

    private final DonationService donationService;
    private final PagedResourcesAssembler<DonationResponse> pagedResourcesAssembler;

    public DonationController(
            DonationService donationService,
            PagedResourcesAssembler<DonationResponse> pagedResourcesAssembler) {
        this.donationService = donationService;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
    }

    @PostMapping
    @PreAuthorize(AUTHENTICATED)
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(
            summary = "Registra uma doação",
            description = """
                    A plataforma **não processa pagamento**: a doação nasce `PENDING`, e                     `paymentInstruction` traz a chave Pix e a referência a informar. Ela só                     conta depois que o administrador confirma o recebimento. `publiclyVisible`                     é a autorização para aparecer, com nome e valor, na lista de apoiadores.""")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Doação registrada"),
            @ApiResponse(responseCode = "400", description = "Valor ausente ou menor que R$ 1,00",
                    content = @Content),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content)
    })
    public DonationResponse create(
            @Valid @RequestBody DonationCreationRequest request, Authentication authentication) {

        return donationService.create(request, authentication);
    }

    @GetMapping("/mine")
    @PreAuthorize(AUTHENTICATED)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Lista as próprias doações", description = "Em qualquer situação.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de doações"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content)
    })
    public PagedModel<EntityModel<DonationResponse>> findMine(
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication authentication) {

        return pagedResourcesAssembler.toModel(
                donationService.findMine(authentication, pageable));
    }

    @GetMapping
    @PreAuthorize(ADMIN_ONLY)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(
            summary = "Fila de doações a conferir",
            description = "Exclusivo de `ROLE_ADMIN`. Sem `status`, devolve as `PENDING`, "
                    + "da mais antiga para a mais nova.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de doações"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Usuário sem `ROLE_ADMIN`",
                    content = @Content)
    })
    public PagedModel<EntityModel<DonationResponse>> findQueue(
            @ModelAttribute DonationSearchRequest request,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.ASC)
            Pageable pageable) {

        return pagedResourcesAssembler.toModel(
                donationService.findQueue(request, pageable));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(DONOR_OR_ADMIN)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(
            summary = "Confirma ou cancela a doação",
            description = """
                    `CONFIRMED` é do administrador, depois de conferir o recebimento.                     `CANCELED` é dele ou do doador. Os dois são definitivos.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Situação alterada"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403",
                    description = "Doação de outra pessoa (`/problems/access-denied`), já "
                            + "concluída, ou doador tentando confirmar "
                            + "(`/problems/forbidden-operation`)", content = @Content),
            @ApiResponse(responseCode = "404", description = "Id inexistente", content = @Content)
    })
    public DonationResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody DonationStatusUpdateRequest request,
            Authentication authentication) {

        return donationService.changeStatus(id, request, authentication);
    }
}
