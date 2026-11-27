# syntax=docker/dockerfile:1

# Etapa 1: build da aplicação
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /workspace

# Copia primeiro apenas os arquivos de dependência para aproveitar melhor o cache do Docker
COPY pom.xml ./
COPY .mvn/ .mvn/
COPY mvnw ./
RUN chmod +x mvnw
RUN ./mvnw -q -DskipTests dependency:go-offline

# Copia o código da aplicação
COPY src ./src

# Compila o projeto
RUN ./mvnw -q -DskipTests package

# Etapa 2: imagem final leve para execução
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Instala curl para o healthcheck
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

# Cria usuário não-root
RUN groupadd --system spring && useradd --system --gid spring --create-home --home-dir /home/spring spring
RUN chown -R spring:spring /app
USER spring

# Copia o JAR gerado na etapa de build
COPY --from=builder --chown=spring:spring /workspace/target/*.jar /app/app.jar

EXPOSE 8080

ENV TZ=America/Sao_Paulo \
    JAVA_OPTS="" \
    SERVER_PORT=8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=5 \
  CMD curl -fsS http://localhost:8080/swagger-ui/index.html >/dev/null || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
