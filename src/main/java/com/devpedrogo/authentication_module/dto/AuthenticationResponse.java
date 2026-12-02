package com.devpedrogo.authentication_module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(name = "AuthenticationResponse", description = "Tokens emitidos para autenticar e renovar uma sessão.")
public class AuthenticationResponse {

    @JsonProperty("access_token")
    @Schema(description = "JWT de acesso. Enviar como `Authorization: Bearer <access_token>`. Expira em 15 minutos.",
            example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhbmFAZXhhbXBsZS5jb20ifQ.signature",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String accessToken;

    @JsonProperty("refresh_token")
    @Schema(description = "Token de renovação opaco, válido por 7 dias. É rotacionado a cada renovação e revogado no logout.",
            example = "550e8400-e29b-41d4-a716-446655440000",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String refreshToken;
}
