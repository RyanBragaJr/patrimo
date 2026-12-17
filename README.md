# Patrimo

**Acervo patrimonial**: o sistema que uma empresa usa para controlar os seus bens, de notebooks, TVs, impressoras e celulares a móveis, eletrodomésticos, carros e motos.

> [!NOTE]
> Em construção, na **fase 4 de 7**. A API já cadastra ativos e pessoas, empresta, reserva sem conflito, manda para o conserto, dá baixa, mostra a linha do tempo, calcula a depreciação e gera a etiqueta com QR code de cada item. O login e a interface em React chegam nas próximas fases.

## O que já funciona

- Cadastro de ativos com **código patrimonial gerado pelo banco** (`PAT-000001`): é o que vai impresso na etiqueta, e nunca muda.
- Oito categorias, cada uma com vida útil e valor residual editáveis. Carros e motos exigem placa, que entra padronizada (`rio-2a18` vira `RIO2A18`) e não se repete.
- Lista com filtros (categoria, status, busca por nome, código ou placa), paginação e ordenação por uma lista fixa de campos.
- **Empréstimos** com devolução prevista opcional e a lista dos atrasados. O "hoje" é o dia de São Paulo, não o do servidor.
- **Reservas** de carros e itens compartilhados por horário, **sem reserva dupla**: quem garante é o próprio banco. Tem a lista do que está livre num horário (`GET /api/ativos/disponiveis`) e a agenda de cada item.
- **Consertos** com fornecedor, custo e resultado. Sem conserto, o item recebe baixa sozinho.
- **Baixa** com motivo (venda, descarte, perda, roubo). É definitiva, e o item continua no banco por causa do histórico.
- **Linha do tempo** de cada item (`GET /api/ativos/{id}/historico`), com empréstimos, retiradas de reserva, consertos e o custo total deles.
- **Depreciação** linear e mensal de cada item numa data (`GET /api/ativos/{id}/depreciacao?em=2026-12-31`), e o **patrimônio em CSV** (`GET /api/relatorios/patrimonio.csv`), pronto para o Excel.
- **Etiqueta com QR code** em SVG, para imprimir (`GET /api/ativos/{id}/etiqueta.svg`).
- Erros sempre no mesmo formato, o **ProblemDetail (RFC 9457)**, com mensagens em português:

  ```json
  {"status": 400, "title": "Bad Request", "detail": "Há campos inválidos na requisição.",
   "campos": {"nome": "não deve estar em branco"}}
  ```

- Documentação interativa da API no Swagger UI.

### Para onde cada item pode ir

Toda mudança de status passa por uma tabela só (`StatusAtivo.podeIrPara`). Fora dela, a API devolve 409 com o motivo: "Não dá para emprestar: o PAT-000001 está em manutenção."

| De \ Para | Disponível | Em uso | Em manutenção | Baixado |
|---|---|---|---|---|
| **Disponível** | | emprestar | abrir conserto | dar baixa |
| **Em uso** | devolver | | quebrou com a pessoa: o empréstimo fecha sozinho | perdido ou roubado: o empréstimo fecha sozinho |
| **Em manutenção** | consertado | | | sem conserto |
| **Baixado** | | | | |

A baixa é definitiva: nada sai de "Baixado".

### Dois pedidos para o mesmo item no mesmo instante

Só um pode levar. Duas travas garantem isso:

- Um índice único parcial no Postgres aceita um só empréstimo aberto por item (`UNIQUE (ativo_id) WHERE devolvido_em IS NULL`).
- A trava otimista (`@Version`) cobre as outras corridas, como abrir um conserto enquanto alguém empresta o mesmo item: quem gravar por último recebe 409.

Um teste dispara 10 empréstimos do mesmo notebook ao mesmo tempo e confere que só 1 deu certo e os outros 9 receberam 409.

### Reserva dupla barrada pelo banco

Um item marcado como reservável (o carro da frota, o notebook da sala de reunião) só sai por reserva, nunca por empréstimo. Duas reservas ativas do mesmo item não podem se sobrepor, e quem garante isso é uma *exclusion constraint* do Postgres:

```sql
CONSTRAINT reserva_sem_conflito EXCLUDE USING gist (
    ativo_id WITH =,
    tstzrange(inicio, bloqueado_ate) WITH &&
) WHERE (status = 'ATIVA')
```

- É um "UNIQUE" com operadores: mesmo item (`=`) e intervalos que se sobrepõem (`&&`). O `btree_gist` deixa os dois no mesmo índice.
- `bloqueado_ate` é o fim mais a folga entre reservas, gravado na criação. A folga não é calculada dentro da constraint porque o Postgres só aceita expressões imutáveis ali, e somar um intervalo a um `timestamptz` depende do fuso.
- Cancelar ou devolver cedo libera o horário, porque só as reservas ativas contam.
- Um horário ocupado devolve 409 com a reserva que ocupa, no campo `conflito`.

Um teste insere duas reservas sobrepostas direto por SQL, sem passar pelo Java, e o Postgres recusa a segunda (erro `23P01`). Outro dispara 10 reservas do mesmo horário ao mesmo tempo: o banco termina com 1.

Esse teste de corrida achou um caso que o de unidade não achava. Diferente do índice único, a exclusion constraint grava no índice **antes** de procurar conflito. Com dois INSERTs ao mesmo tempo, cada um encontra a entrada do outro e espera por ela, e o Postgres desfaz um deles com `deadlock detected` (`40P01`), não com o erro da constraint. A primeira versão devolvia 500 nesse caso; agora os dois erros viram o mesmo 409.

A política de reserva:

| Regra | Valor |
|---|---|
| Duração máxima | 3 dias |
| Antecedência máxima | 30 dias |
| Folga entre uma reserva e a próxima | 30 min (abastecer, limpar) |

### Depreciação conferida na fonte

A conta é linear e mensal, com `BigDecimal`: `(custo − residual) × meses ÷ vida útil`.

- **O mês da compra já conta.** A Receita diz que a depreciação vale "a partir da época em que o bem é instalado, posto em serviço".
- **Arredonda uma vez só**, multiplicando antes de dividir. Somando a parcela de cada mês já arredondada, R$ 1.000,00 em 120 meses daria 8,33 × 120 = R$ 999,60. Assim, o último mês fecha em R$ 1.000,00.
- **O empate no meio do centavo vai para o par** (`HALF_EVEN`), a regra da ABNT (NBR 5891): 250,005 vira 250,00, e 250,015 vira 250,02. Num relatório com muitos itens, os empates não inflam o total.
- O valor contábil nunca fica abaixo do residual, e um item baixado para de depreciar no dia da baixa.

A vida útil inicial de cada categoria vem do Anexo III da [IN RFB nº 1.700/2017](https://normasinternet2.receita.fazenda.gov.br/#/consulta/externa/81268), conferido no texto em vigor:

| Categoria | NCM na tabela | Vida útil | Taxa ao ano |
|---|---|---|---|
| Notebook | 8471 | 5 anos | 20% |
| Celular | 8517 | 5 anos | 20% |
| TV | não tem linha | 5 anos, como os outros eletrônicos | 20% |
| Impressora | 8443 | 10 anos | 10% |
| Móveis | 9403 | 10 anos | 10% |
| Eletrodoméstico | 8418 (geladeira) | 10 anos | 10% |
| Carro | 8703 | 5 anos | 20% |
| Moto | 8711 | 4 anos | 25% |

- A tabela não tem valor residual, então ele começa em 0%. A vida útil e o residual são editáveis por categoria (`PUT /api/categorias/{id}/depreciacao`).
- Um detalhe achado na conferência: no texto original de 2017, a linha dos telefones (8517) dizia "5 anos, 0%". Uma retificação no DOU de 13/04/2017 corrigiu para 20%.
- Os 15 casos da função, como a véspera da compra, o último mês e o empate na moto, foram escritos antes dela, em TDD.

### Etiqueta e relatório

- A etiqueta é um SVG de 30 mm de largura, com o QR e o código embaixo. O QR leva o link `<endereço>/a/PAT-000123`, com o endereço configurável (`patrimo.etiqueta.endereco`). A página que esse link abre chega com a interface, na fase 6.
- O QR usa correção de erro nível Q: ainda é lido com 25% dele arranhado. Um teste desenha o SVG numa imagem e confere que o leitor do ZXing lê o link certo.
- O CSV abre direto no Excel brasileiro: separador `;`, vírgula decimal e BOM UTF-8, para os acentos saírem certos.
- Um nome que começa com `=`, `+`, `-` ou `@` sai com um `'` na frente. Sem isso, um item chamado `=HYPERLINK(...)` viraria uma fórmula ao abrir a planilha (injeção de CSV).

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
| Regras, sem banco | JUnit 5, Mockito, AssertJ | as 16 combinações da tabela de status; os limites da política de reserva (3 dias exatos passam, 1 minuto a mais não); a depreciação nos casos de borda |
| HTTP | `@WebMvcTest`, MockMvc | campo inválido devolve 400 com o nome de cada campo |
| Ponta a ponta | Testcontainers + PostgreSQL 19 | o ciclo inteiro de um notebook até a baixa; a folga entre reservas; 10 empréstimos e 10 reservas simultâneos do mesmo item; a etiqueta lida de volta pelo leitor de QR |

São 159 testes, com 99% das linhas e 95% dos ramos cobertos (JaCoCo). O CI roda tudo a cada push.

Os relógios dos testes de unidade são parados (`Clock.fixed`). Um deles marca 23h de 10/03 em São Paulo, que já é 11/03 no servidor (UTC), e confere que um empréstimo que vence no dia 10 ainda não aparece como atrasado.

Os testes de integração usam um Postgres de verdade, não um H2 parecido. Um bug real mostrou por que isso importa: sem o filtro de busca, o Hibernate mandava o parâmetro nulo como binário (`bytea`) e o Postgres recusava a consulta. Um teste reproduz esse caso e agora roda no CI.

## Stack

Java 21 · Spring Boot 4.2 (Web MVC, Data JPA, Validation) · PostgreSQL 19 · Flyway · springdoc-openapi · ZXing · JUnit 5 · Testcontainers · JaCoCo · Docker · GitHub Actions

## Próximas fases

5. Login e permissões (Spring Security)
6. Interface em React
7. Dados de demonstração e acabamento

## Licença

Todos os direitos reservados. Veja [LICENSE](LICENSE).
