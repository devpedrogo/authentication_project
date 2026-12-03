package com.devpedrogo.authentication_module.dto;

import com.devpedrogo.authentication_module.domain.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "UserProfileResponse", description = "Dados públicos do perfil do usuário autenticado.")
public record UserProfileResponse(
        @Schema(description = "Identificador único da conta.", example = "550e8400-e29b-41d4-a716-446655440000")
        UUID id,
        @Schema(description = "Nome de exibição.", example = "Ana Souza")
        String name,
        @Schema(description = "E-mail usado para login.", example = "ana@example.com")
        String email
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(user.getId(), user.getName(), user.getEmail());
    }
}
