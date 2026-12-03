package com.devpedrogo.authentication_module.integration;

import com.devpedrogo.authentication_module.domain.entity.RefreshToken;
import com.devpedrogo.authentication_module.domain.entity.User;
import com.devpedrogo.authentication_module.repository.RefreshTokenRepository;
import com.devpedrogo.authentication_module.repository.RevokedAccessTokenRepository;
import com.devpedrogo.authentication_module.repository.UserRepository;
import com.devpedrogo.authentication_module.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Optional;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Tag("Layer1")
@DisplayName("Fluxo de autenticação integrado")
class AuthFlowL1Test {

    private static final String AUTH_URL = "/api/v1/auth";
    private static final String PASSWORD = "senha-segura-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private RevokedAccessTokenRepository revokedAccessTokenRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        revokedAccessTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Cadastra usuário, persiste senha protegida e retorna tokens")
    void registerPersistsUserAndRefreshToken() throws Exception {
        String refreshToken = refreshToken(register("ana@example.com"));

        Optional<User> savedUser = userRepository.findByEmail("ana@example.com");
        assertTrue(savedUser.isPresent());
        assertTrue(passwordEncoder.matches(PASSWORD, savedUser.orElseThrow().getPassword()));
        assertNotEquals(PASSWORD, savedUser.orElseThrow().getPassword());

        RefreshToken savedToken = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow();
        assertEquals(savedUser.orElseThrow().getId(), savedToken.getUser().getId());
        assertFalse(savedToken.isRevoked());
    }

    @Test
    @DisplayName("Login autentica credenciais e revoga o refresh token anterior")
    void loginRotatesRefreshToken() throws Exception {
        String registrationToken = refreshToken(register("bia@example.com"));

        String loginToken = refreshToken(mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"bia@example.com","password":"%s"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andExpect(jsonPath("$.refresh_token").isNotEmpty()));

        assertNotEquals(registrationToken, loginToken);
        assertTrue(refreshTokenRepository.findByToken(registrationToken)
                .orElseThrow().isRevoked());
        assertFalse(refreshTokenRepository.findByToken(loginToken)
                .orElseThrow().isRevoked());
    }

    @Test
    @DisplayName("Renova os tokens e revoga o refresh token consumido")
    void refreshTokenRotatesTokens() throws Exception {
        String registrationToken = refreshToken(register("caio@example.com"));

        String refreshedToken = refreshToken(mockMvc.perform(
                        post(AUTH_URL + "/refresh-token")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"refreshToken":"%s"}
                                        """.formatted(registrationToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andExpect(jsonPath("$.refresh_token").isNotEmpty()));

        assertNotEquals(registrationToken, refreshedToken);
        assertTrue(refreshTokenRepository.findByToken(registrationToken)
                .orElseThrow().isRevoked());
        assertFalse(refreshTokenRepository.findByToken(refreshedToken)
                .orElseThrow().isRevoked());
    }

    @Test
    @DisplayName("Rejeita requisição de cadastro com campos inválidos")
    void registerRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"email-invalido","password":"123"}
                                """))
                        .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value(AUTH_URL + "/register"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        assertEquals(0, userRepository.count());
    }

    @Test
    @DisplayName("Retorna erro padronizado para corpo JSON malformado")
    void malformedJsonReturnsStandardBadRequestResponse() throws Exception {
        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido."))
                .andExpect(jsonPath("$.path").value(AUTH_URL + "/register"));
    }

    @Test
    @DisplayName("Rejeita login com e-mail sem cadastro")
    void loginRejectsUnknownEmail() throws Exception {
        mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"desconhecido@example.com","password":"senha-segura-123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Credenciais inválidas."));
    }

    @Test
    @DisplayName("Valida campos obrigatórios de login, refresh e logout")
    void loginAndRefreshRejectInvalidPayloadsWithConsistentErrors() throws Exception {
        mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        mockMvc.perform(post(AUTH_URL + "/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.refreshToken").exists());
    }

    @Test
    @DisplayName("Logout valida o refresh token depois de autenticar o access token")
    void logoutRejectsInvalidPayloadAfterAuthentication() throws Exception {
        String accessToken = accessToken(register("invalid-logout@example.com"));
        mockMvc.perform(post(AUTH_URL + "/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.refreshToken").exists());
    }

    @Test
    @DisplayName("Rejeita cadastro com e-mail já utilizado")
    void registerRejectsDuplicateEmail() throws Exception {
        register("duda@example.com").andExpect(status().isOk());

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Duda","email":"duda@example.com","password":"outra-senha"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("E-mail já cadastrado no sistema."))
                .andExpect(jsonPath("$.path").value(AUTH_URL + "/register"));
        assertEquals(1, userRepository.count());
    }

    @Test
    @DisplayName("Rejeita login com senha incorreta")
    void loginRejectsIncorrectPassword() throws Exception {
        register("eva@example.com").andExpect(status().isOk());

        mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"eva@example.com","password":"senha-incorreta"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Credenciais inválidas."));
    }

    @Test
    @DisplayName("Rejeita refresh token que não existe")
    void refreshTokenRejectsUnknownToken() throws Exception {
        mockMvc.perform(post(AUTH_URL + "/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"token-inexistente"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Refresh token não encontrado no banco de dados."))
                .andExpect(jsonPath("$.path").value(AUTH_URL + "/refresh-token"));
    }

    @Test
    @DisplayName("Rejeita refresh token expirado e revogado")
    void refreshTokenRejectsExpiredAndRevokedTokens() throws Exception {
        String expiredToken = refreshToken(register("expired@example.com"));
        RefreshToken expired = refreshTokenRepository.findByToken(expiredToken).orElseThrow();
        expired.setExpiryDate(Instant.parse("2000-01-01T00:00:00Z"));
        refreshTokenRepository.save(expired);
        refreshTokenRepository.flush();
        assertTrue(refreshTokenRepository.findByToken(expiredToken)
                .orElseThrow().getExpiryDate().isBefore(Instant.now()));

        mockMvc.perform(post(AUTH_URL + "/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(expiredToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(
                        "Refresh token expirado. Por favor, faça login novamente."
                ));

        String revokedToken = refreshToken(register("revoked@example.com"));
        RefreshToken revoked = refreshTokenRepository.findByToken(revokedToken).orElseThrow();
        revoked.setRevoked(true);
        refreshTokenRepository.save(revoked);

        mockMvc.perform(post(AUTH_URL + "/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(revokedToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(
                        "Refresh token revogado. Por favor, faça login novamente."
                ));
    }

    @Test
    @DisplayName("Retorna erro padronizado para JWT inválido")
    void invalidJwtReturnsStandardUnauthorizedResponse() throws Exception {
        mockMvc.perform(get("/api/v1/protected-resource")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Autenticação necessária ou token inválido."))
                .andExpect(jsonPath("$.path").value("/api/v1/protected-resource"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    @DisplayName("Retorna erro padronizado para endpoint protegido sem autenticação")
    void unauthenticatedRequestReturnsStandardUnauthorizedResponse() throws Exception {
        mockMvc.perform(get("/api/v1/protected-resource"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Autenticação necessária ou token inválido."))
                .andExpect(jsonPath("$.path").value("/api/v1/protected-resource"));
    }

    @Test
    @DisplayName("Logout revoga access e refresh token imediatamente")
    void logoutRevokesAccessAndRefreshTokensImmediately() throws Exception {
        ResultActions registration = register("logout@example.com");
        String accessToken = accessToken(registration);
        String refreshToken = refreshToken(registration);
        String tokenId = jwtService.extractTokenId(accessToken);
        assertFalse(revokedAccessTokenRepository.existsById(tokenId));

        mockMvc.perform(post(AUTH_URL + "/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isNoContent());

        assertTrue(revokedAccessTokenRepository.existsById(tokenId));
        assertTrue(refreshTokenRepository.findByToken(refreshToken).orElseThrow().isRevoked());

        mockMvc.perform(get("/api/v1/protected-resource")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Autenticação necessária ou token inválido."));

        mockMvc.perform(post(AUTH_URL + "/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Logout não revoga refresh token pertencente a outro usuário")
    void logoutRejectsAnotherUsersRefreshToken() throws Exception {
        ResultActions firstRegistration = register("logout-owner@example.com");
        ResultActions secondRegistration = register("other-owner@example.com");
        String accessToken = accessToken(firstRegistration);
        String anotherUsersRefreshToken = refreshToken(secondRegistration);

        mockMvc.perform(post(AUTH_URL + "/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(anotherUsersRefreshToken)))
                .andExpect(status().isUnauthorized());

        assertFalse(revokedAccessTokenRepository.existsById(jwtService.extractTokenId(accessToken)));
        assertFalse(refreshTokenRepository.findByToken(anotherUsersRefreshToken)
                .orElseThrow().isRevoked());
    }

    @Test
    @DisplayName("Logout exige access token válido")
    void logoutRequiresValidAccessToken() throws Exception {
        mockMvc.perform(post(AUTH_URL + "/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"token"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Usuário autenticado altera o próprio nome")
    void authenticatedUserCanUpdateOwnName() throws Exception {
        ResultActions registration = register("rename@example.com");
        String accessToken = accessToken(registration);
        User registeredUser = userRepository.findByEmail("rename@example.com").orElseThrow();

        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"  Ana Souza  "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(registeredUser.getId().toString()))
                .andExpect(jsonPath("$.name").value("Ana Souza"))
                .andExpect(jsonPath("$.email").value("rename@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());

        assertEquals("Ana Souza", userRepository.findById(registeredUser.getId()).orElseThrow().getName());

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sem token"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Rejeita nome vazio ou acima do limite")
    void updateNameRejectsInvalidValues() throws Exception {
        String accessToken = accessToken(register("invalid-name@example.com"));

        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted("a".repeat(256))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    @DisplayName("Troca senha e invalida todas as sessões existentes")
    void changePasswordRevokesAllExistingSessions() throws Exception {
        ResultActions registration = register("password-change@example.com");
        String firstAccessToken = accessToken(registration);
        String firstRefreshToken = refreshToken(registration);

        ResultActions login = mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"password-change@example.com","password":"%s"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isOk());
        String currentAccessToken = accessToken(login);
        String currentRefreshToken = refreshToken(login);

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + currentAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"%s","newPassword":"nova-senha-456"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isNoContent());

        User updatedUser = userRepository.findByEmail("password-change@example.com").orElseThrow();
        assertTrue(passwordEncoder.matches("nova-senha-456", updatedUser.getPassword()));
        assertFalse(passwordEncoder.matches(PASSWORD, updatedUser.getPassword()));
        assertEquals(1, updatedUser.getTokenVersion());
        assertTrue(refreshTokenRepository.findByToken(currentRefreshToken).orElseThrow().isRevoked());
        assertTrue(refreshTokenRepository.findByToken(firstRefreshToken).orElseThrow().isRevoked());

        mockMvc.perform(get("/api/v1/protected-resource")
                        .header("Authorization", "Bearer " + currentAccessToken))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/protected-resource")
                        .header("Authorization", "Bearer " + firstAccessToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(AUTH_URL + "/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(currentRefreshToken)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"password-change@example.com","password":"%s"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isUnauthorized());

        ResultActions newLogin = mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"password-change@example.com","password":"nova-senha-456"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andExpect(jsonPath("$.refresh_token").isNotEmpty());

        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + accessToken(newLogin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sessão renovada"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sessão renovada"));
    }

    @Test
    @DisplayName("Senha atual incorreta não altera senha nem invalida sessão")
    void changePasswordRejectsIncorrectCurrentPasswordWithoutSideEffects() throws Exception {
        ResultActions registration = register("wrong-current-password@example.com");
        String accessToken = accessToken(registration);
        String refreshToken = refreshToken(registration);
        User userBefore = userRepository.findByEmail("wrong-current-password@example.com").orElseThrow();
        int tokenVersion = userBefore.getTokenVersion();

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"senha-errada","newPassword":"nova-senha-456"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("A senha atual está incorreta."));

        User userAfter = userRepository.findById(userBefore.getId()).orElseThrow();
        assertEquals(tokenVersion, userAfter.getTokenVersion());
        assertTrue(passwordEncoder.matches(PASSWORD, userAfter.getPassword()));
        assertFalse(refreshTokenRepository.findByToken(refreshToken).orElseThrow().isRevoked());

        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ainda autenticado"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ainda autenticado"));
    }

    @Test
    @DisplayName("Troca de senha valida tamanho e campos obrigatórios")
    void changePasswordRejectsInvalidRequest() throws Exception {
        String accessToken = accessToken(register("invalid-password@example.com"));

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"senha-segura-123","newPassword":"nova-senha-456"}
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"","newPassword":"123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.currentPassword").exists())
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());
    }

    @Test
    @DisplayName("Swagger UI e OpenAPI documentam todas as rotas de autenticação")
    void swaggerDocumentsAllAuthenticationRoutes() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/auth/register'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh-token'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me/password'].patch").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/register'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh-token'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.security[0].bearerAuth").isEmpty())
                .andExpect(jsonPath("$.components.schemas.RegisterRequest.properties.password.description").exists())
                .andExpect(jsonPath("$.components.schemas.AuthenticationResponse.properties.access_token.description").exists())
                .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.fieldErrors.description").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/register'].post.responses['409'].content['*/*'].schema.$ref").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].patch.security[0].bearerAuth").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/users/me/password'].patch.security[0].bearerAuth").isEmpty())
                .andExpect(jsonPath("$.components.schemas.UpdateNameRequest.properties.name.description").exists())
                .andExpect(jsonPath("$.components.schemas.ChangePasswordRequest.properties.currentPassword.description").exists())
                .andExpect(jsonPath("$.components.schemas.ChangePasswordRequest.properties.newPassword.description").exists());
    }

    private ResultActions register(String email) throws Exception {
        return mockMvc.perform(post(AUTH_URL + "/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Usuário de teste","email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andExpect(jsonPath("$.refresh_token").isNotEmpty());
    }

    private String refreshToken(ResultActions result) throws Exception {
        return JsonPath.read(
                result.andReturn().getResponse().getContentAsString(),
                "$.refresh_token"
        );
    }

    private String accessToken(ResultActions result) throws Exception {
        return JsonPath.read(
                result.andReturn().getResponse().getContentAsString(),
                "$.access_token"
        );
    }
}
