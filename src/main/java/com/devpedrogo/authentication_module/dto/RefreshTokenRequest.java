package com.devpedrogo.authentication_module.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "RefreshTokenRequest", description = "Corpo usado para renovar tokens ou encerrar uma sessão.")
public record RefreshTokenRequest(
    @NotBlank(message = "O refresh token é obrigatório")
    @Schema(description = """
            Refresh token atualmente válido, retornado pelo cadastro, login ou renovação mais recente.
            Cada renovação revoga o token enviado. Para logout, deve pertencer ao mesmo usuário
            identificado pelo access token do cabeçalho Authorization.
            """,
            example = "550e8400-e29b-41d4-a716-446655440000", requiredMode = Schema.RequiredMode.REQUIRED)
    String refreshToken
) {}
