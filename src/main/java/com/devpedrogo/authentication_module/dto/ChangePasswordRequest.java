package com.devpedrogo.authentication_module.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "ChangePasswordRequest", description = "Senha atual para confirmação e nova senha da conta.")
public record ChangePasswordRequest(
        @NotBlank(message = "A senha atual é obrigatória")
        @Schema(description = "Senha atual da conta, usada para confirmar a operação.",
                example = "senhaAtual123", format = "password")
        String currentPassword,

        @NotBlank(message = "A nova senha é obrigatória")
        @Size(min = 6, message = "A nova senha deve ter no mínimo 6 caracteres")
        @Schema(description = "Nova senha. Deve ter no mínimo 6 caracteres e será armazenada com BCrypt.",
                example = "novaSenha456", format = "password", minLength = 6)
        String newPassword
) {
}
