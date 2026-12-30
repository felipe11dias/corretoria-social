package com.corretoria.controller;

import com.corretoria.service.SupporterService;
import com.corretoria.vo.v1.request.SupporterSearchRequest;
import com.corretoria.vo.v1.response.SupporterResponse;
import com.corretoria.vo.v1.response.SupporterSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Página pública de apoiadores: só quem aceitou aparecer, só doação confirmada. */
@RestController
@RequestMapping("/api/v1/supporters")
@Tag(name = "Apoiadores", description = "Ranking público de quem doou e aceitou aparecer")
public class SupporterController {

    private final SupporterService supporterService;
    private final PagedResourcesAssembler<SupporterResponse> pagedResourcesAssembler;

    public SupporterController(
            SupporterService supporterService,
            PagedResourcesAssembler<SupporterResponse> pagedResourcesAssembler) {
        this.supporterService = supporterService;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
    }

    @GetMapping
    @Operation(
            summary = "Ranking de apoiadores",
            description = """
                    Endpoint público. `period` aceita `MONTH` (padrão), `YEAR` e `ALL`. A ordem é \
                    sempre a do total doado; `sort` é ignorado. No empate, vem antes quem \
                    chegou ao valor primeiro.""")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Página do ranking"))
    public PagedModel<EntityModel<SupporterResponse>> findRanking(
            @ModelAttribute SupporterSearchRequest request, Pageable pageable) {

        return pagedResourcesAssembler.toModel(
                supporterService.findRanking(request, pageable));
    }

    @GetMapping("/summary")
    @Operation(
            summary = "Total recebido no período",
            description = "Endpoint público. Conta também quem preferiu não aparecer na lista.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Total e número de pessoas"))
    public SupporterSummaryResponse summarize(@ModelAttribute SupporterSearchRequest request) {
        return supporterService.summarize(request);
    }
}
