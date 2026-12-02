package com.devpedrogo.authentication_module.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "RegisterRequest", description = "Dados necessários para criar uma conta de usuário.")
public record RegisterRequest(
    @NotBlank(message = "O nome é obrigatório")
    @Schema(description = "Nome de exibição do usuário.", example = "Ana Souza", minLength = 1, requiredMode = Schema.RequiredMode.REQUIRED)
    String name,

    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "E-mail em formato inválido")
    @Schema(description = "E-mail usado como identificador de login. Deve ser válido e ainda não cadastrado.",
            example = "ana@example.com", format = "email", requiredMode = Schema.RequiredMode.REQUIRED)
    String email,

    @NotBlank(message = "A senha é obrigatória")
    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres")
    @Schema(description = "Senha da conta. Mínimo de 6 caracteres; armazenada com hash BCrypt.",
            example = "senha123", format = "password", minLength = 6, requiredMode = Schema.RequiredMode.REQUIRED)
    String password
) {}
