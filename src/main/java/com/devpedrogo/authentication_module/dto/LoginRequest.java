package com.devpedrogo.authentication_module.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LoginRequest", description = "Credenciais usadas para autenticar uma conta existente.")
public record LoginRequest(
    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "E-mail em formato inválido")
    @Schema(description = "E-mail cadastrado na conta.", example = "ana@example.com",
            format = "email", requiredMode = Schema.RequiredMode.REQUIRED)
    String email,

    @NotBlank(message = "A senha é obrigatória")
    @Schema(description = "Senha da conta.", example = "senha123",
            format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
    String password
) {}
