package com.corretoria.controller;

import com.corretoria.service.RealtorPostService;
import com.corretoria.vo.v1.request.RealtorPostCommentCreationRequest;
import com.corretoria.vo.v1.request.RealtorPostCreationRequest;
import com.corretoria.vo.v1.request.RealtorPostUpdateRequest;
import com.corretoria.vo.v1.response.RealtorPostCommentResponse;
import com.corretoria.vo.v1.response.RealtorPostResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Mural do corretor.
 *
 * <p>Ler é público: o mural é vitrine de presença, e exigir token para lê-lo esvaziaria o
 * propósito. Publicar é do dono do mural; comentar e curtir são de qualquer usuário
 * autenticado — inclusive de outro corretor.
 *
 * <p>A publicação vive sob o corretor ({@code /realtors/{realtorId}/posts}), porque é dele; o
 * comentário e a curtida vivem sob a publicação ({@code /posts/{postId}/...}), porque quem
 * interage já sabe em que post está e não deveria repetir o dono na URL.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Mural", description = "Publicações do corretor, com comentários e curtidas")
public class RealtorPostController {

    /** Ver {@code UserController.BEARER_AUTH}. */
    private static final String BEARER_AUTH = "bearerAuth";

    private static final String AUTHENTICATED = "isAuthenticated()";

    /** Publicar no mural de alguém é falar em nome dele. */
    private static final String OWN_WALL = "@realtorPostSecurity.isOwnWall(#realtorId, authentication)";

    private static final String POST_OWNER_OR_ADMIN =
            "hasRole('ADMIN') or @realtorPostSecurity.isPostOwner(#postId, authentication)";

    /** O dono do mural também modera o que escrevem nele. */
    private static final String COMMENT_DELETER = "hasRole('ADMIN') or "
            + "@realtorPostSecurity.canDeleteComment(#postId, #commentId, authentication)";

    private final RealtorPostService realtorPostService;
    private final PagedResourcesAssembler<RealtorPostResponse> pagedResourcesAssembler;

    public RealtorPostController(
            RealtorPostService realtorPostService,
            PagedResourcesAssembler<RealtorPostResponse> pagedResourcesAssembler) {
        this.realtorPostService = realtorPostService;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
    }

    @PostMapping("/realtors/{realtorId}/posts")
    @PreAuthorize(OWN_WALL)
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Publica no próprio mural",
            description = "Exclusivo do corretor dono do mural.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Publicado"),
            @ApiResponse(responseCode = "400", description = "Conteúdo vazio ou longo demais",
                    content = @Content),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Mural de outro corretor",
                    content = @Content)
    })
    public RealtorPostResponse publish(
            @PathVariable Long realtorId,
            @Valid @RequestBody RealtorPostCreationRequest request,
            Authentication authentication) {

        return realtorPostService.publish(request, authentication);
    }

    @GetMapping("/realtors/{realtorId}/posts")
    @Operation(summary = "Lista o mural do corretor", 
            description = "Endpoint público. Com token, `likedByMe` diz se quem consulta já curtiu.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Página de publicações"))
    public PagedModel<EntityModel<RealtorPostResponse>> findByRealtor(
            @PathVariable Long realtorId,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            Authentication authentication) {

        return pagedResourcesAssembler.toModel(
                realtorPostService.findByRealtor(realtorId, pageable, authentication));
    }

    @PutMapping("/posts/{postId}")
    @PreAuthorize("@realtorPostSecurity.isPostOwner(#postId, authentication)")
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Edita a publicação",
            description = "Exclusivo de quem publicou: nem o administrador fala em nome do corretor.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Publicação atualizada"),
            @ApiResponse(responseCode = "400", description = "Conteúdo vazio ou longo demais",
                    content = @Content),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Publicação de outro corretor",
                    content = @Content)
    })
    public RealtorPostResponse update(
            @PathVariable Long postId,
            @Valid @RequestBody RealtorPostUpdateRequest request,
            Authentication authentication) {

        return realtorPostService.update(postId, request, authentication);
    }

    @DeleteMapping("/posts/{postId}")
    @PreAuthorize(POST_OWNER_OR_ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Exclui a publicação",
            description = "Remove também comentários e curtidas. Dono ou `ROLE_ADMIN`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Publicação excluída"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Publicação de outro corretor",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Publicação inexistente",
                    content = @Content)
    })
    public void delete(@PathVariable Long postId) {
        realtorPostService.delete(postId);
    }

    @DeleteMapping("/posts/{postId}/comments/{commentId}")
    @PreAuthorize(COMMENT_DELETER)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Exclui um comentário",
            description = "De quem comentou, do dono do mural ou de `ROLE_ADMIN`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Comentário excluído"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Comentário de outra pessoa",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Publicação ou comentário inexistente",
                    content = @Content)
    })
    public void deleteComment(@PathVariable Long postId, @PathVariable Long commentId) {
        realtorPostService.deleteComment(postId, commentId);
    }

    @PostMapping("/posts/{postId}/comments")
    @PreAuthorize(AUTHENTICATED)
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Comenta uma publicação",
            description = "Aberto a qualquer usuário autenticado, cliente ou corretor.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Comentário publicado"),
            @ApiResponse(responseCode = "400", description = "Conteúdo vazio ou longo demais",
                    content = @Content),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Publicação inexistente",
                    content = @Content)
    })
    public RealtorPostCommentResponse comment(
            @PathVariable Long postId,
            @Valid @RequestBody RealtorPostCommentCreationRequest request,
            Authentication authentication) {

        return realtorPostService.comment(postId, request, authentication);
    }

    @PutMapping("/posts/{postId}/like")
    @PreAuthorize(AUTHENTICATED)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Curte a publicação",
            description = "Idempotente: curtir de novo não vira uma segunda curtida.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Curtida registrada"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Publicação inexistente",
                    content = @Content)
    })
    public RealtorPostResponse like(@PathVariable Long postId, Authentication authentication) {
        return realtorPostService.like(postId, authentication);
    }

    @DeleteMapping("/posts/{postId}/like")
    @PreAuthorize(AUTHENTICATED)
    @SecurityRequirement(name = BEARER_AUTH)
    @Operation(summary = "Retira a curtida", description = "Idempotente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Curtida retirada"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Publicação inexistente",
                    content = @Content)
    })
    public RealtorPostResponse unlike(@PathVariable Long postId, Authentication authentication) {
        return realtorPostService.unlike(postId, authentication);
    }
}
