# 🔐 Authentication Module

API de autenticação com Spring Boot, PostgreSQL e tokens JWT. Permite cadastrar usuários, iniciar sessão e renovar tokens. 🚀

## 📋 Requisitos

- ☕ Java 21
- 🐘 PostgreSQL

## ⚙️ Configuração

Defina as variáveis de ambiente antes de iniciar a aplicação:

| Variável      | Descrição                                                                                |
| ------------- | ---------------------------------------------------------------------------------------- |
| `DB_URL`      | URL JDBC do PostgreSQL, por exemplo `jdbc:postgresql://localhost:5432/authentication_db` |
| `DB_USER`     | Usuário do banco                                                                         |
| `DB_PASSWORD` | Senha do banco                                                                           |
| `JWT_SECRET`  | Chave usada para assinar os tokens                                                       |

O banco informado em `DB_URL` deve existir. As tabelas são criadas pelo Flyway ao iniciar a aplicação. Configure uma chave `JWT_SECRET` própria e segura, especialmente fora do ambiente local. 🔒

## ▶️ Executar

No Windows, usando PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Em sistemas Unix:

```bash
./mvnw spring-boot:run
```

A API fica disponível em `http://localhost:8080`. A documentação interativa está em `http://localhost:8080/swagger-ui/index.html`. 📚

## 🌐 Endpoints

Todos os endpoints usam o prefixo `/api/v1/auth`.

| Método | Rota             | Descrição                                |
| ------ | ---------------- | ---------------------------------------- |
| `POST` | `/register`      | Cadastra um usuário e retorna tokens     |
| `POST` | `/login`         | Autentica um usuário e retorna tokens    |
| `POST` | `/refresh-token` | Renova os tokens usando um refresh token |
| `POST` | `/logout`        | Revoga a sessão e invalida o access token atual |

Exemplo de cadastro: ✍️

```json
{
  "name": "Ana",
  "email": "ana@example.com",
  "password": "senha123"
}
```

O login recebe `email` e `password`. A renovação recebe `refreshToken`. As respostas de autenticação incluem `access_token` e `refresh_token`. 🎟️

O access token expira em 15 minutos e o refresh token em 7 dias. ⏱️

Para fazer logout, envie o access token no cabeçalho `Authorization: Bearer <access_token>` e o refresh token da sessão no corpo:

```json
{
  "refreshToken": "<refresh_token>"
}
```

O logout revoga os dois tokens no servidor. O `jti` do access token fica bloqueado até sua expiração; registros expirados são removidos periodicamente.

### Minha conta

As rotas abaixo usam o prefixo `/api/v1/users/me` e exigem um access token válido no cabeçalho `Authorization: Bearer <access_token>`.

| Método | Rota | Descrição |
| --- | --- | --- |
| `PATCH` | `/api/v1/users/me` | Atualiza o nome do usuário autenticado |
| `PATCH` | `/api/v1/users/me/password` | Altera a senha e encerra as sessões existentes |

Exemplo de atualização do nome:

```json
{
  "name": "Ana Souza"
}
```

Exemplo de alteração da senha:

```json
{
  "currentPassword": "senhaAtual123",
  "newPassword": "novaSenha456"
}
```

A nova senha precisa ter ao menos 6 caracteres. A senha atual é validada antes da alteração; em caso de sucesso, a nova senha é armazenada com BCrypt, todos os refresh tokens ativos são revogados e a versão de sessão é incrementada para invalidar imediatamente os access tokens anteriores. O usuário precisa fazer login novamente.

## 🧪 Testes

```powershell
.\mvnw.cmd test
```

Em sistemas Unix, use `./mvnw test`.

Os testes de integração exercitam os endpoints de autenticação com H2 em memória. No Windows, execute:

```powershell
.\.github\integration-tests\run-layer1-tests.ps1
```

Em sistemas Unix, execute `bash .github/integration-tests/run-layer1-tests.sh`.

## 🐳 Docker Compose

### Requisitos

- Docker
- Docker Compose

### Variáveis de ambiente

Para execução local, você pode sobrescrever os valores padrão com as variáveis do terminal:

```bash
export POSTGRES_PASSWORD=sua_senha_forte
export JWT_SECRET=sua_chave_jwt_muito_segura
```

### Executar a aplicação

```bash
docker compose up --build
```

A aplicação fica disponível em:

- http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui/index.html

### Parar a aplicação

```bash
docker compose down
```

### Ver logs

```bash
docker compose logs -f app
```

A stack executa a API e um banco PostgreSQL em containers isolados, com volume persistente para o banco de dados.
