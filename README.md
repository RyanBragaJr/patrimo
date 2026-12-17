# Patrimo

**Acervo patrimonial**: o sistema que uma empresa usa para controlar os seus bens, de notebooks, TVs, impressoras e celulares a móveis, eletrodomésticos, carros e motos.

> [!NOTE]
> Em construção, na **fase 1 de 7**. A API já cadastra, lista, edita e exclui ativos. Empréstimos, consertos, reservas sem conflito, depreciação, etiquetas com QR code, login e a interface em React chegam nas próximas fases.

## O que já funciona

- Cadastro de ativos com **código patrimonial gerado pelo banco** (`PAT-000001`): é o que vai impresso na etiqueta, e nunca muda.
- Oito categorias. Carros e motos exigem placa, que entra padronizada (`rio-2a18` vira `RIO2A18`) e não se repete.
- Lista com filtros (categoria, status, busca por nome, código ou placa), paginação e ordenação por uma lista fixa de campos.
- Erros sempre no mesmo formato, o **ProblemDetail (RFC 9457)**, com mensagens em português:

  ```json
  {"status": 400, "title": "Bad Request", "detail": "Há campos inválidos na requisição.",
   "campos": {"nome": "não deve estar em branco"}}
  ```

- Documentação interativa da API no Swagger UI.

## Como rodar

Só precisa do Docker:

```bash
docker compose up --build
```

- API: <http://localhost:8093/api/ativos>
- Swagger UI: <http://localhost:8093/swagger-ui.html>

### Para desenvolver

Precisa do Java 21 e do Docker. O Maven vem junto, pelo wrapper (`mvnw`; no Windows, `mvnw.cmd`).

```bash
./mvnw spring-boot:test-run   # sobe a API com um Postgres descartável (Testcontainers)
./mvnw verify                 # todos os testes + relatório de cobertura em target/site/jacoco/index.html
```

## Testes

| Camada | Ferramentas | Exemplo do que é testado |
|---|---|---|
| Regras, sem banco | JUnit 5, Mockito, AssertJ | carro sem placa não passa; placa de outro ativo dá conflito |
| HTTP | `@WebMvcTest`, MockMvc | campo inválido devolve 400 com o nome de cada campo |
| Ponta a ponta | Testcontainers + PostgreSQL 19 | o banco gera o código `PAT-000001`; placa repetida devolve 409 |

São 38 testes, com 98% das linhas e 100% dos ramos cobertos (JaCoCo). O CI roda tudo a cada push.

Os testes de integração usam um Postgres de verdade, não um H2 parecido. Um bug real mostrou por que isso importa: sem o filtro de busca, o Hibernate mandava o parâmetro nulo como binário (`bytea`) e o Postgres recusava a consulta. Um teste reproduz esse caso e agora roda no CI.

## Stack

Java 21 · Spring Boot 4.2 (Web MVC, Data JPA, Validation) · PostgreSQL 19 · Flyway · springdoc-openapi · JUnit 5 · Testcontainers · JaCoCo · Docker · GitHub Actions

## Próximas fases

2. Empréstimos, consertos e a linha do tempo de cada item
3. Reservas de carros e itens compartilhados **sem reserva dupla**, garantida pelo próprio banco (*exclusion constraint* do Postgres)
4. Depreciação e etiquetas com QR code
5. Login e permissões (Spring Security)
6. Interface em React
7. Dados de demonstração e acabamento

## Licença

Todos os direitos reservados. Veja [LICENSE](LICENSE).
