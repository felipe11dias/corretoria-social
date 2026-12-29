package com.corretoria.controller;

import com.corretoria.service.RealtorProfileService;
import com.corretoria.vo.v1.response.RealtorProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Perfil público do corretor. Distinto de {@code /users/{id}}, que é o cadastro privado. */
@RestController
@RequestMapping("/api/v1/realtors")
@Tag(name = "Corretores", description = "Perfil público do corretor")
public class RealtorProfileController {

    private final RealtorProfileService realtorProfileService;

    public RealtorProfileController(RealtorProfileService realtorProfileService) {
        this.realtorProfileService = realtorProfileService;
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Consulta o perfil do corretor",
            description = """
                    Endpoint público: nome, reputação, seguidores e anúncios no ar, sem dado de \
                    contato. Com token, `followedByMe` diz se quem consulta o acompanha.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil do corretor"),
            @ApiResponse(responseCode = "404",
                    description = "Id inexistente ou de quem não é corretor", content = @Content)
    })
    public RealtorProfileResponse findById(@PathVariable Long id, Authentication authentication) {
        return realtorProfileService.findById(id, authentication);
    }
}
