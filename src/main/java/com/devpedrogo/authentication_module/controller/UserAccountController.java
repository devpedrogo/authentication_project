package com.devpedrogo.authentication_module.controller;

import com.devpedrogo.authentication_module.domain.entity.User;
import com.devpedrogo.authentication_module.dto.ApiErrorResponse;
import com.devpedrogo.authentication_module.dto.ChangePasswordRequest;
import com.devpedrogo.authentication_module.dto.UpdateNameRequest;
import com.devpedrogo.authentication_module.dto.UserProfileResponse;
import com.devpedrogo.authentication_module.service.UserAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
@Tag(name = "Minha conta", description = "Operações sobre o perfil da pessoa autenticada.")
@SecurityRequirement(name = "bearerAuth")
public class UserAccountController {

    private final UserAccountService userAccountService;

    @PatchMapping
    @Operation(
            summary = "Alterar meu nome",
            description = "Atualiza o nome de exibição da conta identificada pelo access token. E-mail e senha não são alterados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil atualizado",
                    content = @Content(schema = @Schema(implementation = UserProfileResponse.class))),
            @ApiResponse(responseCode = "400", description = "Nome ausente ou maior que 255 caracteres",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Access token ausente, inválido ou revogado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<UserProfileResponse> updateName(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateNameRequest request
    ) {
        return ResponseEntity.ok(userAccountService.updateName(user, request));
    }

    @PatchMapping("/password")
    @Operation(
            summary = "Alterar minha senha",
            description = """
                    Exige access token válido e a senha atual correta. A nova senha deve ter pelo menos 6 caracteres.
                    Em caso de sucesso, a senha é armazenada com BCrypt e todas as sessões existentes são invalidadas:
                    access tokens anteriores passam a falhar na validação e refresh tokens ativos são revogados.
                    Será necessário autenticar novamente com a nova senha.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Senha alterada; todas as sessões anteriores foram invalidadas"),
            @ApiResponse(responseCode = "400", description = "Senha atual ou nova ausente, ou nova senha inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Access token ausente, inválido ou revogado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "400", description = "Senha atual incorreta",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userAccountService.changePassword(user, request);
        return ResponseEntity.noContent().build();
    }
}
