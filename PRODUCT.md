# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Stack

React + TypeScript + Vite, compilado junto e servido pelo próprio Spring Boot: uma imagem Docker só e a mesma origem da API, então o cookie de sessão e o CSRF da fase 5 funcionam sem CORS. No desenvolvimento, o proxy do Vite manda `/api` para a API. Decidido pelo Ryan em 17/12/2026.

## Users

- **Gestor** (papel GESTOR), no computador do escritório: cadastra os bens e as pessoas, empresta e recebe de volta, registra consertos e baixas, dá login às pessoas, confere a depreciação e tira o patrimônio em CSV.
- **Colaborador** (papel COLABORADOR), no celular: abre o link do QR da etiqueta colada no item, consulta o acervo e a agenda, reserva para si (o carro da frota, o projetor da sala) e cancela as próprias reservas.

## Product Purpose

O Patrimo é o acervo patrimonial de uma empresa: o controle dos bens, de notebooks e celulares a móveis, ar-condicionado, carros, caminhões e empilhadeiras. Ele responde onde está cada item, com quem, até quando, quanto vale hoje e o que já aconteceu com ele.

Na fase 6, o sucesso é a interface provar que é um produto de verdade. Quem abre o repositório (recrutador ou dev avaliando o portfólio de estágio do Ryan) entende em um minuto, pelo README e pela demo, um sistema que uma empresa usaria, e vê na tela o que o back-end faz de difícil.

## Positioning

- A reserva sem conflito é garantida pelo próprio banco (exclusion constraint do Postgres, com a folga entre uma reserva e a próxima), não só por uma checagem na aplicação.
- A depreciação é linear e mensal, pela tabela da Receita (IN RFB 1.700/2017, Anexo III) conferida na fonte, com o valor de hoje de cada item.
- A etiqueta leva ao item de três jeitos: o QR com o link (`<endereço>/a/PAT-000123`) para a câmera, o código de barras para o leitor USB e o código em letra grande para digitar, se ela estragar.
- O código patrimonial (`PAT-000001`) é gerado pelo banco e nunca muda.
- É feito para empresa brasileira: português, CSV para o Excel brasileiro, placas Mercosul, "hoje" no fuso de São Paulo.

## Operating Context

- No escritório, o gestor usa o navegador do computador, com a etiqueta impressa e a planilha do contador por perto.
- No corredor ou no estacionamento, o colaborador aponta a câmera do celular para o QR do item e cai na página dele. Por isso o cookie de sessão é SameSite=Lax.
- Na avaliação, o recrutador roda `docker compose up` ou vê as imagens do README.

## Capabilities and Constraints

- A API das fases 1 a 5 está pronta:
  - ativos em 23 categorias, cada uma com vida útil e valor residual;
  - pessoas;
  - empréstimos, com a lista dos atrasados;
  - reservas por horário, com o que está livre num período e a agenda de cada item;
  - consertos e baixa (venda, descarte, perda, roubo);
  - a linha do tempo de cada item;
  - a depreciação numa data e o patrimônio em CSV;
  - a etiqueta em SVG;
  - login por sessão, usuários e `/api/eu`.
- O item tem um status: disponível, em uso, no conserto ou baixado. As transições permitidas estão no back-end.
- O login é por sessão, com cookie HttpOnly. O CSRF vai no cookie `XSRF-TOKEN` e volta no cabeçalho `X-XSRF-TOKEN`, e a resposta do login já traz o token novo.
- O colaborador consulta o acervo, a agenda e as categorias, cuida de `/api/eu` e reserva só para si. Todo o resto é do gestor. A interface esconde o que o papel não pode, mas quem garante é a API.
- Os erros chegam como ProblemDetail (RFC 9457), com mensagens em português e os erros de cada campo em `campos`.
- O repositório é privado até a fase 7, e a licença é "todos os direitos reservados".
- O link do QR não mostra nenhum dado sem login: pede o login e, depois de entrar, abre a página do item.
- **Fora por enquanto:** os dados de demonstração (fase 7).

## Brand Commitments

- O nome é **Patrimo**, com o subtítulo "acervo patrimonial".
- A voz é português do Brasil, em frases curtas e diretas, como as mensagens da API ("Você só pode reservar para você.").
- Todo o Patrimo é em modo escuro, pedido do Ryan em 17/12/2026 ("Pode deixa o Patrimo todo em modo escuro por favor"). A única área clara é a etiqueta, para a câmera e o leitor conseguirem ler.
- Um pouco de cor, com padrão e sem arco-íris, pedido do Ryan em 18/12/2026: azul para o que está ativo, verde para livre, amarelo para atraso e vermelho para erro. O resto é cinza.

## Evidence on Hand

- Não há dados reais de empresa. Os dados de demonstração chegam na fase 7. Até lá, nada de números, clientes ou depoimentos inventados.
- O README documenta a tabela da Receita, os testes e as decisões técnicas.

## Product Principles

1. O que o back-end garante aparece na tela: o conflito de reserva, o valor de hoje e o histórico são o produto, não um detalhe.
2. Cada papel vê o seu trabalho. O gestor vê o acervo inteiro; o colaborador, o item na mão e as suas reservas.
3. A etiqueta é a porta de entrada: do QR ao item em um toque.
4. Verdade antes de enfeite: valores, datas e prazos vêm da API e da Receita, nunca inventados.

## Accessibility & Inclusion

WCAG 2.2 AA: tudo funciona pelo teclado e com leitor de tela, o contraste mínimo é de 4,5:1, e o foco fica sempre visível.
