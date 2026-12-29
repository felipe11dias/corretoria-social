package com.corretoria.controller;

import com.corretoria.service.AuthenticationService;
import com.corretoria.service.PasswordRecoveryService;
import com.corretoria.vo.v1.request.LoginRequest;
import com.corretoria.vo.v1.request.PasswordRecoveryRequest;
import com.corretoria.vo.v1.request.PasswordResetRequest;
import com.corretoria.vo.v1.response.AuthResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticação", description = "Emissão de token JWT")
public class AuthController {

    private final AuthenticationService authenticationService;
    private final PasswordRecoveryService passwordRecoveryService;

    public AuthController(
            AuthenticationService authenticationService,
            PasswordRecoveryService passwordRecoveryService) {
        this.authenticationService = authenticationService;
        this.passwordRecoveryService = passwordRecoveryService;
    }

    @PostMapping("/login")
    @Operation(
            summary = "Autentica e emite o token JWT",
            description = """
                    Endpoint público. `login` aceita o login ou o e-mail do cadastro. \
                    Credencial inválida responde 401 com a mesma mensagem \
                    tanto para login inexistente quanto para senha errada — distinguir os \
                    casos permitiria enumerar contas válidas.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token emitido"),
            @ApiResponse(responseCode = "400",
                    description = "Campos obrigatórios ausentes (`/problems/validation-error`)",
                    content = @Content),
            @ApiResponse(responseCode = "401",
                    description = "Credenciais inválidas (`/problems/authentication-failed`)",
                    content = @Content)
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authenticationService.authenticate(request));
    }

    @PostMapping("/password-recovery")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(
            summary = "Pede o link de redefinição de senha",
            description = """
                    Endpoint público. Responde 202 exista ou não uma conta com este e-mail, para \
                    não revelar quem está cadastrado. O link enviado vale por tempo limitado e \
                    invalida os anteriores. Há um limite de envios por conta a cada hora; o \
                    excesso é ignorado e responde o mesmo 202.""")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Pedido recebido"),
            @ApiResponse(responseCode = "400", description = "E-mail ausente ou inválido",
                    content = @Content)
    })
    public void requestPasswordRecovery(@Valid @RequestBody PasswordRecoveryRequest request) {
        passwordRecoveryService.requestRecovery(request);
    }

    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Define uma senha nova com o token recebido",
            description = "Endpoint público. O token funciona uma vez só. Os JWT emitidos antes "
                    + "da redefinição deixam de valer.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Senha redefinida"),
            @ApiResponse(responseCode = "400",
                    description = "Link inválido ou vencido "
                            + "(`/problems/invalid-password-reset-token`), confirmação divergente "
                            + "(`/problems/invalid-password`) ou campos inválidos",
                    content = @Content)
    })
    public void resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        passwordRecoveryService.reset(request);
    }
}
