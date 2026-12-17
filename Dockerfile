# Etapa 1: compila e empacota com o Maven Wrapper (não precisa de Maven instalado)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
# Os testes rodam no CI (o Testcontainers precisa de Docker); aqui só empacota. O cache guarda as dependências entre builds.
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -q -DskipTests package

# Etapa 2: só o Java para rodar, sem shell e sem usuário root
FROM gcr.io/distroless/java21-debian13:nonroot
COPY --from=build /src/target/patrimo.jar /app/patrimo.jar
EXPOSE 8080
CMD ["/app/patrimo.jar"]
