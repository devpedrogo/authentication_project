package com.devpedrogo.authentication_module.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "Authentication Module API",
        version = "1.0",
        description = """
            API REST para cadastro e autenticação de usuários com JWT.
            O access token deve ser enviado como `Authorization: Bearer <token>` em rotas protegidas.
            Access tokens expiram em 15 minutos; refresh tokens expiram em 7 dias e são rotacionados
            a cada renovação. O logout invalida imediatamente os dois tokens da sessão.
            """
    )
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT"
)
public class OpenApiConfig {
}
