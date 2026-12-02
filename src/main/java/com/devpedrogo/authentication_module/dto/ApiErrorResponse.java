package com.devpedrogo.authentication_module.dto;

import org.springframework.http.HttpStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@Schema(name = "ApiErrorResponse", description = "Formato consistente retornado quando uma requisição falha.")
public record ApiErrorResponse(
        @Schema(description = "Instante em que o erro ocorreu, em UTC.", example = "2026-12-01T22:30:00Z")
        Instant timestamp,
        @Schema(description = "Código HTTP numérico.", example = "400")
        int status,
        @Schema(description = "Nome padrão do status HTTP.", example = "Bad Request")
        String error,
        @Schema(description = "Descrição legível do erro.", example = "A requisição contém campos inválidos.")
        String message,
        @Schema(description = "Caminho da requisição que gerou o erro.", example = "/api/v1/auth/register")
        String path,
        @Schema(description = "Mensagens de validação indexadas pelo nome do campo. Vazio quando não há erro de campo.",
                example = "{\"email\":\"E-mail em formato inválido\",\"password\":\"A senha deve ter no mínimo 6 caracteres\"}")
        Map<String, String> fieldErrors
) {
    public static ApiErrorResponse of(HttpStatus status, String message, String path) {
        return new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                Map.of()
        );
    }

    public static ApiErrorResponse withFieldErrors(
            HttpStatus status,
            String message,
            String path,
            Map<String, String> fieldErrors
    ) {
        return new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                Map.copyOf(fieldErrors)
        );
    }
}
