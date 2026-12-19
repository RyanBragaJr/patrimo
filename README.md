# Patrimo

**Acervo patrimonial**: o sistema que uma empresa usa para controlar os seus bens, de notebooks, TVs, impressoras e celulares a móveis, eletrodomésticos, carros e motos.

> [!NOTE]
> **Quer ver funcionando?** Um comando do Docker sobe uma empresa fictícia já pronta, com logins de gestor e de colaborador: [Ver funcionando](#ver-funcionando).

![Painel Hoje: as saídas e devoluções do dia, com dois atrasos acesos em amarelo e, ao lado, o cartão do item escolhido, com a etiqueta e os botões de registrar a devolução e avisar a pessoa](docs/hoje.png)

O gestor abre o dia no computador. Na página de cada item, os botões são só os que a situação dele permite agora, e a etiqueta está pronta para imprimir:

![Página do item para o gestor: o cartão de um carro em uso, com quem está e quando volta, a etiqueta com código de barras e QR, e os botões de registrar a devolução, reservar, registrar conserto, dar baixa e editar; ao lado, as próximas reservas, o valor de hoje e a linha do tempo](docs/item.png)

O colaborador aponta a câmera do celular para a etiqueta e reserva dali mesmo:

<img src="docs/item-celular.png" width="300" alt="Página de um carro no celular: situação, categoria, placa, local, modelo e o botão Reservar para mim">

## O que já funciona

- Cadastro de ativos com **código patrimonial gerado pelo banco** (`PAT-000001`): é o que vai impresso na etiqueta, e nunca muda.
- 23 categorias, da informática à frota pesada, cada uma com vida útil e valor residual editáveis. Carros, motos, caminhões, vans e ônibus exigem placa, que entra padronizada (`rio-2a18` vira `RIO2A18`) e não se repete.
- Lista com filtros (categoria, status, busca por nome, código, placa ou número de série), paginação e ordenação por uma lista fixa de campos.
- **Empréstimos** com devolução prevista opcional e a lista dos atrasados. O "hoje" é o dia de São Paulo, não o do servidor.
- **Reservas** de carros e itens compartilhados por horário, **sem reserva dupla**: quem garante é o próprio banco. Tem a lista do que está livre num horário (`GET /api/ativos/disponiveis`) e a agenda de cada item.
- **Consertos** com fornecedor, custo e resultado. Sem conserto, o item recebe baixa sozinho.
- **Baixa** com motivo (venda, descarte, perda, roubo). É definitiva, e o item continua no banco por causa do histórico.
- **Linha do tempo** de cada item (`GET /api/ativos/{id}/historico`), com empréstimos, retiradas de reserva, consertos e o custo total deles.
- **Depreciação** linear e mensal de cada item numa data (`GET /api/ativos/{id}/depreciacao?em=2026-12-31`), e o **patrimônio em CSV** (`GET /api/relatorios/patrimonio.csv`), pronto para o Excel.
- **Etiqueta com QR code e código de barras** em SVG, para imprimir (`GET /api/ativos/{id}/etiqueta.svg`).
- **Login e permissões**: o gestor faz tudo; o colaborador consulta o acervo e reserva para si.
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
| Desktop, Tablet, Servidor | 8471 | 5 anos | 20% |
| Equipamento de rede | 8517 | 5 anos | 20% |
| Monitor, Projetor | 8528, não tem linha | 5 anos, como a TV | 20% |
| Ar-condicionado | 8415 | 10 anos | 10% |
| Bebedouro | 8418 | 10 anos | 10% |
| Caminhão | 8704 | 4 anos | 25% |
| Van e ônibus (10 lugares ou mais) | 8702 | 4 anos | 25% |
| Empilhadeira | 8427 | 10 anos | 10% |
| Ferramenta elétrica | 8508 | 5 anos | 20% |
| Gerador | 8502 | 10 anos | 10% |
| Câmera | 8525 | 5 anos | 20% |
| Áudio e vídeo | 8518, não tem linha | 5 anos, como a TV | 20% |

- A tabela não tem valor residual, então ele começa em 0%. A vida útil e o residual são editáveis por categoria (`PUT /api/categorias/{id}/depreciacao`).
- Duas pegadinhas da tabela:
  - A furadeira elétrica tem 5 anos, e não os 10 da linha 8467: a tabela ainda usa o código antigo dela, 8508 ("ferramentas eletromecânicas de motor elétrico").
  - A câmera digital fica no 8525, com 5 anos. A linha 9006, com 10 anos, é a da câmera de filme.
- Outro detalhe achado na conferência: no texto original de 2017, a linha dos telefones (8517) dizia "5 anos, 0%". Uma retificação no DOU de 13/04/2017 corrigiu para 20%.
- Os 15 casos da função, como a véspera da compra, o último mês e o empate na moto, foram escritos antes dela, em TDD.

### Etiqueta e relatório

- A etiqueta é um SVG de 50 × 30 mm, com três jeitos de chegar ao mesmo item:
  - o **QR** é para a câmera do celular. Ele leva o link `<endereço>/a/PAT-000123`, com o endereço configurável (`patrimo.etiqueta.endereco`). Sem login, a página pede o login e depois volta para o item;
  - o **código de barras** (Code 128) é para o leitor USB do gestor, que "digita" o código na busca do topo e abre o item;
  - o **código em letra grande** é para digitar na mesma busca quando a etiqueta está estragada demais para os dois.
- O QR usa correção de erro nível Q: ainda é lido com 25% dele arranhado. Os testes desenham o SVG numa imagem, estragam pedaços dela e conferem que o leitor do ZXing ainda chega ao item.
- O CSV abre direto no Excel brasileiro: separador `;`, vírgula decimal e BOM UTF-8, para os acentos saírem certos.
- Um nome que começa com `=`, `+`, `-` ou `@` sai com um `'` na frente. Sem isso, um item chamado `=HYPERLINK(...)` viraria uma fórmula ao abrir a planilha (injeção de CSV).

### Login e permissões

O login é por sessão, com o Spring Security: `POST /api/login` com os campos `email` e `senha`, num formulário. Deu certo, a resposta é 204 com o cookie da sessão; deu errado, 401 com "E-mail ou senha incorretos.". Uma conta desativada recebe o mesmo erro, no mesmo tempo de resposta, para a API não revelar quem tem login. `POST /api/logout` sai.

| Rota | Anônimo | Colaborador | Gestor |
|---|---|---|---|
| Swagger, `/v3/api-docs`, `/actuator/health` | ✔ | ✔ | ✔ |
| Ver ativos, disponíveis, agenda e categorias | 401 | ✔ | ✔ |
| `/api/eu`: quem sou, trocar a senha, minhas reservas e meus empréstimos | 401 | ✔ | ✔ |
| Reservar e cancelar reserva | 401 | só para si e só as suas (403) | ✔ |
| Todo o resto: cadastros, empréstimos, consertos, baixa, depreciação, CSV, etiqueta, usuários | 401 | 403 | ✔ |

- A matriz fica num arquivo só ([`Permissoes.java`](src/main/java/io/github/ryanbragajr/patrimo/seguranca/Permissoes.java)), e a última regra fecha tudo o que não está nela. Um teste chama cada rota como anônimo, colaborador e gestor. Outro lista as rotas da aplicação: uma rota nova que ninguém pôs na matriz faz o build falhar.
- **CSRF**, pensando na interface em React: o token vai no cookie `XSRF-TOKEN`, que o JavaScript lê, e volta no cabeçalho `X-XSRF-TOKEN` em todo POST, PUT e DELETE. Até o login exige o token, para outro site não conseguir logar alguém numa conta dele.
- **O que um colega vê:** na agenda de um item e no aviso de horário ocupado, o colaborador vê quem reservou e quando. O e-mail, o setor e as observações só vão para quem fez a reserva e para o gestor.
- O cookie da sessão é `HttpOnly` e `SameSite=Lax`. Lax, e não Strict, porque o link do QR abre no celular vindo de fora.
- **Senhas** seguem a [NIST SP 800-63B-4](https://pages.nist.gov/800-63-4/sp800-63b.html): no mínimo 15 caracteres, sem regra de maiúscula, número ou símbolo, e sem troca periódica. Ficam em bcrypt (`{bcrypt}$2a$...`).
- O bcrypt só lê os primeiros 72 bytes da senha. Por isso a API recusa uma senha nova com mais de 72 bytes em UTF-8 (cada letra com acento conta 2), em vez de cortar o resto em silêncio.
- O gestor dá o acesso a uma pessoa na ficha dela, em Pessoas, e recebe uma senha temporária, que aparece uma vez só. A pessoa troca em Minha conta. Não dá para desativar nem rebaixar o último gestor.
- **Limite de tentativas:** depois de 5 senhas erradas seguidas, a próxima espera 1 minuto, depois 2, 4, 8 e no máximo 15, com 429 e `Retry-After`. Acertar a senha zera a conta. A tentativa conta antes de a senha ser conferida, então 20 pedidos ao mesmo tempo não passam juntos. Vale por e-mail, exista ele ou não, para a resposta não revelar quem tem login. A senha atual, em Minha conta, entra no mesmo limite.
- **Senha vazada:** ao trocar a senha, a API consulta o [Have I Been Pwned](https://haveibeenpwned.com/Passwords) e recusa a que já apareceu em vazamentos. Só os 5 primeiros caracteres do hash saem do servidor. Se a consulta falhar ou passar de 2 segundos, a troca segue, com um aviso no log.
- **Sessão encerrada na hora:** desativar alguém, mudar o papel ou gerar uma senha nova derruba as sessões abertas da pessoa. Trocar a própria senha derruba as outras e mantém a atual.
- **Limites conhecidos:**
  - a contagem de tentativas fica na memória (até 10 mil e-mails) e zera quando o servidor reinicia;
  - quem sabe o e-mail de alguém consegue fazer essa pessoa esperar até 15 minutos para entrar;
  - a NIST manda desativar a senha depois de 100 erros seguidos. Aqui há só a espera, para ninguém conseguir trancar o gestor de fora.
- **Fica para depois**:
  - o segundo fator e o "esqueci minha senha" por e-mail;
  - tirar da resposta da API ao colaborador o valor de compra e o número de série dos itens. A interface já não mostra os dois.

## Ver funcionando

Só precisa do Docker. Este comando sobe uma empresa fictícia, com 34 itens, 8 pessoas, atrasos, reservas e histórico:

```bash
docker compose -f compose.demo.yaml up --build
```

Abra <http://localhost:8094> e entre com a senha `patrimo-demonstracao`:

| E-mail | Papel | O que ver |
|---|---|---|
| `helena@empresa.example` | Gestor | o painel do dia, com os atrasos, e o acervo inteiro |
| `bruno@empresa.example` | Colaborador | reservar um item e ver o que está com ele, em Meus itens (tente no tamanho do celular) |

Os dados ficam na memória e são montados a partir da hora em que você sobe: parou, recomeça do zero. Eles estão num arquivo fora do programa ([`demo/`](demo/R__empresa_ficticia.sql)), que a instalação normal nunca carrega.

## Como rodar

Para usar de verdade, com os dados guardados num volume do Docker:

```bash
docker compose up --build
```

- Interface: <http://localhost:8093/>
- API: <http://localhost:8093/api/ativos>
- Swagger UI: <http://localhost:8093/swagger-ui.html>

Na primeira subida, o Patrimo cria o gestor `admin@patrimo.local` com uma senha sorteada e a escreve uma vez no log:

```bash
docker compose logs app | grep "Primeiro acesso"
```

A porta abre só nesta máquina (`127.0.0.1`). Para usar na rede da empresa, com o celular lendo as etiquetas, ponha na frente um proxy com HTTPS que mande o cabeçalho `X-Forwarded-Proto` e suba o app com `SERVER_FORWARD_HEADERS_STRATEGY=native`: assim os cookies saem como `Secure`. Troque também o endereço que vai no QR (`PATRIMO_ETIQUETA_ENDERECO`).

Entre na interface com esse e-mail e essa senha, e troque a senha em Minha conta (o seu nome, no topo). Para testar a API pelo Swagger, entre antes em `POST /api/login` ("Try it out", e-mail e senha): o Swagger devolve o token de CSRF sozinho.

### Para desenvolver

Precisa do Java 21, do Node 24 e do Docker. O Maven vem junto, pelo wrapper (`mvnw`; no Windows, `mvnw.cmd`).

```bash
./mvnw spring-boot:test-run   # sobe a API com um Postgres descartável (Testcontainers)
./mvnw verify                 # todos os testes da API + relatório de cobertura em target/site/jacoco/index.html
```

A interface fica em `frontend/`. Com a API rodando na porta 8093 (pelo Docker ou pelo comando acima), o Vite repassa `/api` para ela, e tudo fica na mesma origem, sem CORS:

```bash
cd frontend
npm ci
npm run dev    # http://localhost:5173, atualiza a cada mudança
npm test       # os testes da interface

npx playwright install --only-shell chromium   # só na primeira vez
npm run e2e                                    # os testes no navegador: sobem a demonstração sozinhos
```

Na imagem Docker, o build do Vite entra no jar, e o próprio Spring entrega a interface.

## Testes

| Camada | Ferramentas | Exemplo do que é testado |
|---|---|---|
| Regras, sem banco | JUnit 5, Mockito, AssertJ | as 16 combinações da tabela de status; os limites da política de reserva (3 dias exatos passam, 1 minuto a mais não); a depreciação nos casos de borda |
| HTTP | `@WebMvcTest`, MockMvc | campo inválido devolve 400 com o nome de cada campo |
| Ponta a ponta | Testcontainers + PostgreSQL 19 | o ciclo inteiro de um notebook até a baixa; a folga entre reservas; 10 empréstimos e 10 reservas simultâneos do mesmo item; a etiqueta lida de volta, o QR e as barras |
| Segurança | MockMvc e HTTP de verdade, com cookies | cada rota como anônimo, colaborador e gestor; o login sem o token de CSRF; a senha de 100 caracteres que devolve 401, e não 500 |
| Interface | Vitest, Testing Library, axe-core | quem abre o QR sem login entra e volta para o item; a linha atrasada fica acesa até o "Visto"; se o item troca de mãos com o formulário aberto, a devolução não entra no empréstimo de outra pessoa; o token de CSRF só vai em quem escreve; nenhuma tela com erro de acessibilidade |
| Navegador | Playwright, axe-core, a demonstração inteira no Docker | o colaborador abre o QR no celular, entra, reserva e cancela; duas pessoas pedem o mesmo horário; quem perde o acesso cai no login no clique seguinte; todas as telas com o contraste de verdade e sem erro no console |

A API tem 368 testes, com 99% das linhas e 94% dos ramos cobertos (JaCoCo), a interface tem 68, e mais 8 usam o sistema inteiro num navegador. O CI roda tudo a cada push.

Os relógios dos testes de unidade são parados (`Clock.fixed`). Um deles marca 23h de 10/03 em São Paulo, que já é 11/03 no servidor (UTC), e confere que um empréstimo que vence no dia 10 ainda não aparece como atrasado.

Os testes de integração usam um Postgres de verdade, não um H2 parecido. Um bug real mostrou por que isso importa: sem o filtro de busca, o Hibernate mandava o parâmetro nulo como binário (`bytea`) e o Postgres recusava a consulta. Um teste reproduz esse caso e agora roda no CI.

Os testes no navegador também pagaram o próprio custo no primeiro dia: quando o gestor cortava o acesso de alguém, a tela dessa pessoa quebrava em vez de ir para o login. Nos testes da interface a API falsa respondia na hora, e isso escondia o defeito.

## Stack

Java 21 · Spring Boot 4.2 (Web MVC, Data JPA, Validation, Security) · PostgreSQL 19 · Flyway · springdoc-openapi · ZXing · React 19 · TypeScript · Vite · TanStack Query · JUnit 5 · Testcontainers · JaCoCo · Vitest · Testing Library · Playwright · axe-core · Docker · GitHub Actions

## Licença

Todos os direitos reservados. Veja [LICENSE](LICENSE).
