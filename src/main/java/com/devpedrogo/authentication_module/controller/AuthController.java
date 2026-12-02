package com.devpedrogo.authentication_module.controller;

import com.devpedrogo.authentication_module.domain.entity.User;
import com.devpedrogo.authentication_module.dto.AuthenticationResponse;
import com.devpedrogo.authentication_module.dto.LoginRequest;
import com.devpedrogo.authentication_module.dto.RefreshTokenRequest;
import com.devpedrogo.authentication_module.dto.RegisterRequest;
import com.devpedrogo.authentication_module.service.AuthService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.devpedrogo.authentication_module.dto.ApiErrorResponse;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Cadastro, login, renovação de tokens e encerramento de sessão.")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(
            summary = "Cadastrar usuário",
            description = """
                    Cria uma conta com papel `USER`, armazena a senha usando BCrypt e inicia a sessão.
                    Retorna um access token JWT (15 minutos) e um refresh token (7 dias).
                    Esta rota é pública e não exige Bearer token.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuário cadastrado e tokens emitidos",
                    content = @Content(schema = @Schema(implementation = AuthenticationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Campos obrigatórios ausentes ou inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Já existe uma conta com este e-mail",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AuthenticationResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(
            summary = "Autenticar usuário",
            description = """
                    Valida e-mail e senha e emite um novo par de tokens.
                    O novo login revoga o refresh token ativo anterior desse usuário.
                    Esta rota é pública e não exige Bearer token.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credenciais válidas; tokens emitidos",
                    content = @Content(schema = @Schema(implementation = AuthenticationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Campos obrigatórios ausentes ou e-mail inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "E-mail ou senha incorretos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AuthenticationResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh-token")
    @Operation(
            summary = "Renovar tokens",
            description = """
                    Valida e consome o refresh token informado, revogando-o e retornando um novo par.
                    Envie o refresh token mais recente: após cada renovação, o token anterior deixa de ser válido.
                    Esta rota é pública e não exige access token.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens renovados; o refresh token anterior foi revogado",
                    content = @Content(schema = @Schema(implementation = AuthenticationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Refresh token ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Refresh token inexistente, expirado ou revogado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AuthenticationResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request));
    }

    @PostMapping("/logout")
    @Operation(
            summary = "Encerrar sessão",
            description = """
                    Revoga imediatamente o access token apresentado no Bearer e o refresh token do corpo.
                    Os dois tokens devem pertencer à mesma sessão/usuário. Após o sucesso, o access token
                    não poderá mais acessar rotas protegidas e o refresh token não poderá ser renovado.
                    Resposta sem corpo (204). Requer access token válido.
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sessão encerrada; sem corpo de resposta"),
            @ApiResponse(responseCode = "400", description = "Refresh token ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Access token inválido/revogado ou refresh token não associado ao usuário",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> logout(
            @Parameter(hidden = true)
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @Valid @RequestBody RefreshTokenRequest request,
            @AuthenticationPrincipal User user
    ) {
        String accessToken = authorization.substring("Bearer ".length());
        authService.logout(accessToken, request.refreshToken(), user);
        return ResponseEntity.noContent().build();
    }
}
