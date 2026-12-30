package com.corretoria.controller;

import com.corretoria.service.RealtorSubscriptionService;
import com.corretoria.vo.v1.request.RealtorSubscriptionSearchRequest;
import com.corretoria.vo.v1.request.RealtorSubscriptionStatusUpdateRequest;
import com.corretoria.vo.v1.response.RealtorSubscriptionResponse;
import com.corretoria.vo.v1.response.SubscriptionPlanResponse;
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
 * Assinatura do corretor.
 *
 * <p>Compra destaque visual, identificado como tal. Não muda a ordem da busca nem o alcance das
 * propostas, e por isso nenhum outro endpoint consulta a assinatura para decidir permissão.
 */
@RestController
@RequestMapping("/api/v1/subscriptions")
@Tag(name = "Assinaturas", description = "Destaque pago dos anúncios do corretor")
public class RealtorSubscriptionController {

    /** Ver {@code UserController.BEARER_AUTH}. */
    private static final String BEARER_AUTH = "bearerAuth";

    private static final String REALTOR_ONLY = "hasRole('REALTOR')";

    private static final String ADMIN_ONLY = "hasRole('ADMIN')";

    private static final String OWNER_OR_ADMIN =
            "hasRole('ADMIN') or @realtorSubscriptionSecurity.isOwner(#id, authentication)";

    private final RealtorSubscriptionService realtorSubscriptionService;
    private final PagedResourcesAssembler<RealtorSubscriptionResponse> pagedResourcesAssembler;

    public RealtorSubscriptionController(
            RealtorSubscriptionService realtorSubscriptionService,
            PagedResourcesAssembler<RealtorSubscriptionResponse> pagedResourcesAssembler) {
        this.realtorSubscriptionService = realtorSubscriptionService;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
    }

    @GetMapping("/plan")
    @Operation(
            summary = "Plano em vigor",
            description = "Endpoint público: preço e quantos dias de destaque ele compra.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Plano em vigor"))
    public SubscriptionPlanResponse currentPlan() {
        return realtorSubscriptionService.currentPlan();
    }

    @PostMapping
    @PreAuthorize(REALTOR_ONLY)
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(
            summary = "Pede um período de destaque",
            description = """
                    Exclusivo de `ROLE_REALTOR` e sem corpo: preço e duração são os do plano em                     vigor. Nasce `PENDING`, com `paymentInstruction`. Pedir com uma assinatura                     ativa renova com antecedência: o novo período começa quando o atual termina.""")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido registrado"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Usuário sem `ROLE_REALTOR`",
                    content = @Content),
            @ApiResponse(responseCode = "409",
                    description = "Já existe um pedido aguardando pagamento "
                            + "(`/problems/duplicate-resource`)", content = @Content)
    })
    public RealtorSubscriptionResponse subscribe(Authentication authentication) {
        return realtorSubscriptionService.subscribe(authentication);
    }

    @GetMapping("/mine")
    @PreAuthorize(REALTOR_ONLY)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Lista as próprias assinaturas", description = "Da mais nova para a mais antiga.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de assinaturas"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Usuário sem `ROLE_REALTOR`",
                    content = @Content)
    })
    public PagedModel<EntityModel<RealtorSubscriptionResponse>> findMine(
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication authentication) {

        return pagedResourcesAssembler.toModel(
                realtorSubscriptionService.findMine(authentication, pageable));
    }

    @GetMapping
    @PreAuthorize(ADMIN_ONLY)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(
            summary = "Fila de assinaturas a conferir",
            description = "Exclusivo de `ROLE_ADMIN`. Sem `status`, devolve as `PENDING`, "
                    + "da mais antiga para a mais nova.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de assinaturas"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Usuário sem `ROLE_ADMIN`",
                    content = @Content)
    })
    public PagedModel<EntityModel<RealtorSubscriptionResponse>> findQueue(
            @ModelAttribute RealtorSubscriptionSearchRequest request,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.ASC)
            Pageable pageable) {

        return pagedResourcesAssembler.toModel(
                realtorSubscriptionService.findQueue(request, pageable));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(OWNER_OR_ADMIN)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(
            summary = "Ativa ou cancela a assinatura",
            description = """
                    `ACTIVE` é do administrador, depois de conferir o pagamento. `CANCELED`                     desiste de um pedido pendente (corretor ou administrador) ou encerra um                     período já pago (só administrador).""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Situação alterada"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403",
                    description = "Assinatura de outro corretor (`/problems/access-denied`) ou "
                            + "mudança que não cabe a quem pede "
                            + "(`/problems/forbidden-operation`)", content = @Content),
            @ApiResponse(responseCode = "404", description = "Id inexistente", content = @Content)
    })
    public RealtorSubscriptionResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody RealtorSubscriptionStatusUpdateRequest request,
            Authentication authentication) {

        return realtorSubscriptionService.changeStatus(id, request, authentication);
    }
}
