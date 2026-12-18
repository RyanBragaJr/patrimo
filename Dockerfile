# Etapa 1: a interface (React + Vite) vira arquivos estáticos; o vite.config.ts os grava em /src/main/resources/static
FROM node:24-alpine AS interface
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY frontend/ ./
RUN npm run build

# Etapa 2: compila e empacota com o Maven Wrapper (não precisa de Maven instalado), já com a interface dentro
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
COPY --from=interface /src/main/resources/static/ src/main/resources/static/
# Os testes rodam no CI (o Testcontainers precisa de Docker); aqui só empacota. O cache guarda as dependências entre builds.
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -q -DskipTests package

# Etapa 3: só o Java para rodar, sem shell e sem usuário root
FROM gcr.io/distroless/java21-debian13:nonroot
COPY --from=build /src/target/patrimo.jar /app/patrimo.jar
EXPOSE 8080
CMD ["/app/patrimo.jar"]
