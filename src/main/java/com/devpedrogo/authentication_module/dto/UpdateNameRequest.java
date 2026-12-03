package com.devpedrogo.authentication_module.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateNameRequest", description = "Novo nome de exibição do usuário autenticado.")
public record UpdateNameRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 255, message = "O nome deve ter no máximo 255 caracteres")
        @Schema(description = "Nome de exibição da conta.", example = "Ana Souza", minLength = 1, maxLength = 255)
        String name
) {
}
