---
name: Patrimo
description: Acervo patrimonial. O dia da empresa como um painel de embarque, todo em modo escuro.
colors:
  tinta: "#0b0d10"
  painel: "#151a1f"
  painel-alto: "#1c2127"
  divisa: "#2a3139"
  texto: "#e8e9eb"
  texto-2: "#a3aab2"
  rotulo: "#8c939b"
  aco: "#6b7178"
  azul: "#6cb6ff"
  azul-claro: "#93caff"
  faixa: "#164a7d"
  faixa-texto: "#bcd9f5"
  livre: "#4ade94"
  alerta: "#ffd400"
  erro: "#ff7a70"
  branco: "#ffffff"
typography:
  numeral:
    fontFamily: "'Barlow Condensed', 'Barlow', system-ui, sans-serif"
    fontSize: "2.5rem"
    fontWeight: 700
    lineHeight: 1
    letterSpacing: "0.02em"
    fontFeature: "tnum"
  titulo-pagina:
    fontFamily: "'Barlow Condensed', 'Barlow', system-ui, sans-serif"
    fontSize: "2.125rem"
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: "0.01em"
  hora:
    fontFamily: "'Barlow Condensed', 'Barlow', system-ui, sans-serif"
    fontSize: "1.375rem"
    fontWeight: 700
    lineHeight: 1.1
    fontFeature: "tnum"
  titulo-secao:
    fontFamily: "'Barlow Condensed', 'Barlow', system-ui, sans-serif"
    fontSize: "0.8125rem"
    fontWeight: 600
    lineHeight: 1.2
    letterSpacing: "0.1em"
  rotulo:
    fontFamily: "'Barlow Condensed', 'Barlow', system-ui, sans-serif"
    fontSize: "0.75rem"
    fontWeight: 600
    lineHeight: 1.2
    letterSpacing: "0.1em"
  nome-do-item:
    fontFamily: "'Barlow', system-ui, sans-serif"
    fontSize: "1.125rem"
    fontWeight: 600
    lineHeight: 1.3
  texto:
    fontFamily: "'Barlow', system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.5
  texto-menor:
    fontFamily: "'Barlow', system-ui, sans-serif"
    fontSize: "0.8125rem"
    fontWeight: 400
    lineHeight: 1.3
  codigo-grande:
    fontFamily: "'Red Hat Mono', ui-monospace, monospace"
    fontSize: "2.5rem"
    fontWeight: 500
    lineHeight: 1
    letterSpacing: "0.02em"
    fontFeature: "tnum"
  codigo:
    fontFamily: "'Red Hat Mono', ui-monospace, monospace"
    fontWeight: 500
    fontFeature: "tnum"
rounded:
  raio: "4px"
  painel: "6px"
  cartao: "8px"
spacing:
  xxs: "0.25rem"
  xs: "0.375rem"
  sm: "0.625rem"
  md: "1rem"
  lg: "1.375rem"
  xl: "1.75rem"
components:
  botao:
    backgroundColor: "transparent"
    textColor: "{colors.texto}"
    rounded: "{rounded.raio}"
    padding: "0 1rem"
    height: "44px"
  botao-hover:
    backgroundColor: "{colors.painel-alto}"
  botao-principal:
    backgroundColor: "{colors.azul}"
    textColor: "{colors.tinta}"
    rounded: "{rounded.raio}"
    padding: "0 1rem"
    height: "44px"
  botao-principal-hover:
    backgroundColor: "{colors.azul-claro}"
  campo:
    backgroundColor: "{colors.tinta}"
    textColor: "{colors.texto}"
    rounded: "{rounded.raio}"
    padding: "0.5rem 0.75rem"
    height: "44px"
  passe:
    backgroundColor: "{colors.painel-alto}"
    textColor: "{colors.texto}"
    rounded: "{rounded.cartao}"
  passe-topo:
    backgroundColor: "{colors.faixa}"
    textColor: "{colors.texto}"
    padding: "1.125rem 1.375rem 1rem"
  passe-etiqueta:
    backgroundColor: "{colors.branco}"
    rounded: "{rounded.raio}"
    width: "18rem"
  painel-do-dia:
    backgroundColor: "{colors.painel}"
    rounded: "{rounded.painel}"
    padding: "1.375rem 1.5rem 0.5rem"
  linha-acesa:
    backgroundColor: "{colors.alerta}"
    textColor: "{colors.tinta}"
  linha-selecionada:
    backgroundColor: "{colors.painel-alto}"
  botao-visto:
    backgroundColor: "{colors.tinta}"
    textColor: "{colors.texto}"
    rounded: "{rounded.raio}"
    padding: "0 0.75rem"
    height: "32px"
  formulario-em-linha:
    backgroundColor: "{colors.painel}"
    rounded: "{rounded.cartao}"
    padding: "1.25rem 1.375rem"
---

# Design System: Patrimo

## Overview

**Creative North Star: "Painel de embarque"**

O dia da empresa é um painel de partidas: as saídas e devoluções de empréstimos e reservas em ordem de horário, e a linha atrasada fica acesa até alguém ver. O item é um cartão de embarque: segmentos com rótulo, uma linha picotada e, no canhoto, a etiqueta com o código de barras, o QR e as ações. O Patrimo recusa o modelo de painel administrativo com cartões de KPI e gráficos de enfeite: o que o back-end garante (o atraso, a reserva sem conflito, o valor de hoje, o QR) é o que aparece na tela.

Todo o Patrimo é escuro, a pedido do Ryan (17/12/2026). A tinta é o chão, os painéis sobem em dois degraus de ardósia, e o texto claro carrega a hierarquia. A cor entra em dose pequena e com papel fixo (pedido do Ryan em 18/12/2026: mais cor, com padrão e sem virar arco-íris): azul para o que está ativo, verde para o que está livre, amarelo só para o que mudou ou atrasou (hoje, só o atraso) e vermelho para erro. A única área clara é o quadro branco da etiqueta, para a câmera e o leitor conseguirem ler. A família tipográfica é a de um painel de aeroporto sem o jargão: numerais condensados e tabulares, rótulos curtos em caixa alta, códigos e placas em mono.

A fonte de verdade é `frontend/src/tokens.css` (paleta, fontes, raio, movimento e as classes globais `.botao`, `.campo`, `.rotulo`, `.codigo`, `.erro`, `.aviso`, `.oculto`, `.titulo-pagina`, `.titulo-secao`). Os componentes de tela usam CSS Modules ao lado de cada `.tsx`.

**Key Characteristics:**
- Escuro em toda parte; só a etiqueta é clara.
- Quatro cores, cada uma com um papel só; o resto é cinza.
- Um amarelo só, e só para mudança e atraso, com texto em tinta quando é fundo.
- Toda situação tem uma luz ao lado do texto, igual em todas as telas.
- Hierarquia por tipo e degrau de painel, sem sombra decorativa.
- Tabelas e listas em ordem de tempo, números tabulares.
- Ações dentro do contexto (no canhoto do passe, na linha), sem janelas modais.

## Colors

Uma escala de tinta e ardósia com texto claro, um azul de destaque, um verde, um amarelo de painel e um vermelho suave só para erro. Contrastes calculados (WCAG 2.x) contra tinta / painel / painel-alto.

### Primary
- **Azul** (#6cb6ff): o que está ativo. O fundo do botão principal (texto em tinta, 9,05:1; hover em **azul claro**, #93caff, 11,24:1), o sublinhado da tela e da aba abertas, os links, o cursor do campo, a caixa marcada e a luz do que está em uso ou marcado (9,05 / 8,15 / 7,54).
- **Faixa** (#164a7d): o mesmo azul, fundo, no topo do passe e do cartão do login, como a faixa colorida de um cartão de embarque. Texto em cima: texto (7,48:1) no código e na marca, **faixa texto** (#bcd9f5, 6,23:1) no nome e no subtítulo. Também é o fundo do `::selection`.

### Secondary
- **Verde livre** (#4ade94): só a luz do item disponível e da linha que está na hora ("Agora") (11,27 / 10,14 / 9,39).
- **Amarelo de alerta** (#ffd400): a linha atrasada ainda não vista no painel do dia (fundo inteiro da linha), o segmento "Situação" do passe quando atrasado, e o texto "Atrasado há…" ou "Atrasada" depois de visto. Como fundo, sempre com texto em tinta (13,59:1). Como texto sobre o escuro: 13,59 / 12,23 / 11,32.

### Neutral
- **Tinta** (#0b0d10): o chão de todas as telas, o fundo dos campos, o texto sobre o amarelo e sobre o botão principal, os recortes do picote. Também é a `theme-color` do `index.html`.
- **Painel** (#151a1f): o painel do dia, os formulários abertos em linha, o fundo da busca do topo.
- **Painel alto** (#1c2127): o passe, o cartão do login, a linha selecionada da tabela e o hover do botão.
- **Divisa** (#2a3139): a linha entre itens, as bordas dos painéis e do passe (1,48 / 1,33 / 1,23; é decoração, não precisa de 3:1).
- **Texto** (#e8e9eb): o texto principal (16,02 / 14,41 / 13,34) e o anel de foco.
- **Texto 2** (#a3aab2): o texto secundário, a data, os links da navegação inativos, os avisos (8,29 / 7,46 / 6,90).
- **Rótulo** (#8c939b): rótulos em caixa alta, cabeçalhos de tabela, o texto menor nas células, o placeholder, as contagens das abas (6,27 / 5,64 / 5,22).
- **Aço** (#6b7178): só borda de campo e de botão, e o tracejado do picote (3,95 / 3,55 / 3,29). Como texto não passa de 4,5:1: nunca usar para texto.
- **Erro** (#ff7a70): a mensagem de erro da API e a borda do campo inválido (7,66 / 6,89 / 6,38).
- **Branco** (#ffffff): o fundo da etiqueta. Mais nada.

### Named Rules
**Regra de Um Papel por Cor.** Azul é ativo, verde é livre, amarelo é atraso, vermelho é erro. Uma informação nova usa uma dessas, no mesmo papel, ou fica em cinza; não se soma uma quinta cor. Categoria, setor, papel da pessoa e tipo de movimento são texto, sem cor.

**Regra da Luz.** A situação aparece sempre como texto com uma luz de 10px ao lado (`Sinal`). A forma repete o que a cor diz, para quem não distingue as cores: cheia, está acontecendo; anel, ainda não começou (azul) ou já acabou (cinza); metade, no conserto.

**Regra do Amarelo Único.** O amarelo de alerta só marca o que mudou ou atrasou. A cor nunca informa sozinha: o texto ao lado diz "Atrasado há…" ou "Atrasada".

**Regra da Etiqueta Clara.** Nenhum painel, cartão ou seção é claro; só a etiqueta. O preenchimento claro do botão principal é de controle, não de área.

**Regra do Aço.** O aço (#6b7178) passa 3:1 para borda de controle e falha como texto. Texto apagado usa rótulo ou texto 2.

## Typography

**Painel (display):** Barlow Condensed 600/700, com fallback Barlow e `system-ui`. Números, horas, títulos de página, a marca e os rótulos curtos em caixa alta.
**Texto (body):** Barlow 400/500/600, fallback `system-ui`. Tudo o que se lê em frase.
**Código (mono):** Red Hat Mono 500, fallback `ui-monospace`. O código patrimonial (`PAT-000123`), a placa Mercosul e o número de série, sempre com números tabulares.

As fontes vêm do `@fontsource` em `main.tsx`, só o subconjunto latino e só os pesos usados (Barlow 400/500/600, Barlow Condensed 600/700, Red Hat Mono 500). Um peso novo é uma importação nova.

### Hierarchy
- **Numeral** (Barlow Condensed 700, 2.5rem/1, 0.02em, tabular): o relógio do painel do dia, que encolhe para 2rem abaixo de 600px, e o valor de hoje do item, que usa o mesmo corpo sem o espaçamento de 0.02em.
- **Marca** (Barlow Condensed 700, 1.375rem/1 na barra, 3rem/1 no login, 0.02em): só a palavra "Patrimo".
- **Título de página** (Barlow Condensed 700, 2.125rem/1.1, 0.01em; `.titulo-pagina`): o `h1` de cada tela.
- **Hora** (Barlow Condensed 700, 1.375rem/1.1, tabular): a coluna de horário do painel.
- **Código grande** (Red Hat Mono 500, 2.5rem/1, 0.02em): o código no topo do passe.
- **Nome do item** (Barlow 600, 1.125rem/1.3, `text-wrap: balance`, cor texto 2): o nome sob o código no passe.
- **Título de seção** (Barlow Condensed 600, 0.8125rem/1.2, 0.1em, caixa alta, cor rótulo; `.titulo-secao`): o `h2` das seções e dos formulários ("Próximas reservas", "Valor de hoje", "Cadastrar item").
- **Rótulo** (Barlow Condensed 600, 0.75rem/1.2, 0.1em, caixa alta, cor rótulo; `.rotulo`): o `dt` dos segmentos do passe e o `th` das tabelas.
- **Texto** (Barlow 400, 1rem/1.5): o padrão do `body`.
- **Texto menor** (Barlow 400, 0.8125rem/1.3, cor rótulo): a segunda linha de uma célula (`small`: categoria, setor, origem). Erro e a conta no topo usam 0.875rem.

### Named Rules
**Regra do Número em Coluna.** Todo número que se compara com outro (hora, data, valor, contagem, período) usa `font-variant-numeric: tabular-nums`.

**Regra do Código em Mono.** Código patrimonial, placa e número de série sempre em `.codigo`, também dentro de frases e de campos (o campo de placa recebe `className="codigo"`).

## Layout

- **Moldura:** barra do topo com `min-height` 56px e `padding` 0 1.75rem; conteúdo com `padding` 1.5rem 1.75rem 3rem. Quem encolhe primeiro é a busca (até 10rem). Até 1080px, a navegação desce para uma linha só dela, com a busca ainda em cima. Até 640px, a busca do topo some (fica a do acervo), a navegação vai de ponta a ponta da tela e o conteúdo ganha 6rem embaixo para o polegar. As cinco telas do gestor cabem em 375px; abaixo disso, a navegação rola de lado.
- **Hoje:** grade `minmax(0, 1fr) 430px` com 1.5rem de vão; o passe fica `sticky` a 1.5rem do topo. Abaixo de 1100px vira uma coluna, com o passe embaixo (até 34rem).
- **Item:** grade `430px minmax(0, 1fr)` com 2rem; o passe à esquerda, os detalhes à direita até 44rem. Abaixo de 900px, uma coluna com o passe primeiro.
- **Listas (Acervo, Movimentos, Pessoas; `Lista.module.css`):** título, contagem e o botão de cadastrar numa linha; o formulário aberto logo abaixo; depois os filtros e a tabela. A busca vai até 40rem. Movimentos troca a busca por abas (Reservas, Empréstimos, Consertos) e um "Mostrar".
- **Ficha da pessoa:** abre numa linha da tabela, embaixo da pessoa, com dados e acesso lado a lado (`minmax(22rem, 1fr)`); no celular, fica presa na largura da tela enquanto a tabela rola.
- **Valores e Minha conta:** uma coluna de até 44rem.
- **Meus itens:** uma coluna de até 48rem, com "Emprestados a você" em cima e "Suas reservas" embaixo.
- **Entrar:** o cartão centralizado, `min(100%, 26rem)`, em `100dvh`.
- **Ritmo:** múltiplos de 1/8 de rem (0.25, 0.375, 0.5, 0.625, 0.75, 1, 1.25, 1.375, 1.5, 1.75, 2). Célula de tabela 0.75rem 0.625rem; segmento do passe 0.625rem 0; item de lista 0.75rem 0 a 1rem 0 com `border-top` em divisa.
- **Alvo de toque:** 44px de altura para botão, campo, aba e link da navegação. As exceções do build são a busca do topo e o "Sair" (36px) e o Visto (32px). Numa tela nova, use 44px.
- **Tabelas largas** ficam dentro de um contêiner com `overflow-x: auto`; nunca encolhem colunas até quebrar o código. O contêiner também é `position: relative`: sem isso, o texto `.oculto` dos botões, que é absoluto, escapa dele e alarga a página no celular.

## Elevation & Depth

Plano, por degraus de cor: tinta, painel, painel alto. A profundidade vem do degrau e da borda de 1px em divisa, nunca de sombra projetada.

**Shadow Vocabulary** (as únicas `box-shadow` do build, todas internas e estruturais):
- `inset 0 0 0 1px var(--divisa)`: o contorno dos recortes do picote.
- `inset 0 2px 0 var(--tinta), inset 0 -2px 0 var(--tinta)`: a linha acesa que também é a selecionada, para dizer qual atraso o passe está mostrando.

**Regra do Plano.** Nenhum componente flutua. Se algo precisa se destacar, ele sobe um degrau (painel para painel alto) ou ganha a borda de divisa.

## Shapes

- **Raio** (4px, `--raio`): botões, campos, busca, o botão Visto, o link "Pular para o conteúdo" e a etiqueta.
- **Painel** (6px): o painel do dia.
- **Cartão** (8px): o passe, o cartão do login e os formulários abertos em linha.
- **Bordas:** 1px divisa entre itens e em volta dos painéis; 1px aço em controles; 2px azul embaixo da aba ou do link ativo; 2px tracejado aço no picote.
- **O picote:** uma linha `2px dashed` aço, recuada 1rem dos lados, com dois recortes de 16px em tinta que cobrem a borda do cartão; só a metade de dentro de cada recorte mostra o contorno (`clip-path: inset`). É a forma que diz "passe" e separa o corpo do canhoto.

## Components

### Botões
Retos e baixos, como teclas de balcão.
- **`.botao`:** fundo transparente, borda 1px aço, texto claro em 600, raio 4px, `min-height` 44px, `padding` 0 1rem. Hover: fundo painel alto e borda texto 2, com transição de 160ms. Serve para ações secundárias e para links com cara de botão (`<a className="botao">`, `<Link className="botao">`).
- **`.botao .botao-principal`:** fundo e borda em azul, texto em tinta (9,05:1). Hover: azul claro. Uma por contexto: a ação que a tela existe para fazer ("Registrar devolução", "Reservar para mim", "Confirmar reserva", "Entrar", "Cadastrar item").
- **Pendente:** `aria-disabled="true"` com opacidade 0.55 e `cursor: not-allowed`; o texto muda para o gerúndio ("Registrando…", "Reservando…", "Cancelando…"). O `onClick` ou o `onSubmit` checa `isPending` e não repete o pedido.
- **Visto:** botão pequeno (32px) em tinta com texto claro, dentro da linha acesa. Leva texto oculto com o código ("Visto: atraso do PAT-000123").

### Campos (`Campo.tsx` + `.campo`)
Rótulo visível em cima, controle embaixo, erro da API logo abaixo.
- `Campo` recebe `id`, `rotulo` e `erro` e entrega ao filho `id`, `name`, `aria-invalid` e `aria-describedby` ligados ao `<p className="erro">`. O nome do campo é o mesmo nome que a API devolve em `campos` do ProblemDetail.
- Controle: fundo tinta, borda 1px aço, raio 4px, 44px, `padding` 0.5rem 0.75rem. Foco: borda texto e anel de 2px sem recuo. Inválido: borda erro. Placeholder em rótulo, só para formato ("ABC1D23"), nunca no lugar do rótulo.
- Grupos de campos relacionados (o período da reserva) vão num `fieldset` com `legend` oculta.

### Passe (`componentes/Passe.tsx`)
O componente-assinatura: o cartão de embarque do item. Use para um item por vez: a página do item e o lado do Hoje, onde ocupa a coluna de 430px. Para vários itens, use tabela ou lista. O login repete a forma com CSS próprio (`Entrar.module.css`), sem usar o componente.
- **Topo:** a faixa azul, com o código grande em mono e o nome em Barlow 600; o título é `h2` por padrão e `h1` quando o passe é a página (`titulo="h1"`).
- **Segmentos:** `dl` em duas colunas; cada segmento é `{ rotulo, valor, alerta? }`, com o rótulo em `.rotulo` e o valor em 500. A situação entra como `<SinalDoItem>` ou `<Sinal>`; `alerta: true` pinta de amarelo outro valor atrasado (a data em "Volta"). Placa e número de série entram como `<span className="codigo">`. Campo vazio diz "Não informado".
- **Picote:** aparece só quando há canhoto (etiqueta ou ações), `aria-hidden`.
- **Etiqueta:** `etiquetaDe={id}` mostra o SVG de `/api/ativos/{id}/etiqueta.svg` em 18rem sobre branco, com `alt` que diz o código, e o link "Imprimir a etiqueta". As barras vão em cima, de ponta a ponta; embaixo, o QR e o código em letra grande. Só para o gestor.
- **Canhoto (`children`):** as ações, em `flex` com `flex: 1 1 11rem` (lado a lado no desktop, empilhadas no celular, ao alcance do polegar). Pode receber um formulário aberto em linha no lugar dos botões, sem moldura: ele já está dentro de um cartão.
- **Quais ações:** a página do item mostra só as que a situação permite, na ordem de `item/acoes.ts`; a primeira é o botão principal.

### Painel do dia (Hoje)
A tabela de partidas: hora, código, item, com, movimento, situação, em ordem de tempo.
- Cabeçalho com o título, a data por extenso, o atalho "N itens no conserto" e o relógio em numeral.
- Abas de filtro (Todos, Saídas, Devoluções, Atrasados) são `button` com `aria-pressed` num `role="group"`, com a contagem em rótulo. A ativa tem sublinhado de 2px em azul e peso 600.
- O nome do item na linha é um `button` que escolhe o item para o passe (`aria-current` na linha escolhida). A linha escolhida sobe para painel alto.
- **Linha acesa:** atraso ainda não visto, fundo amarelo inteiro com texto e luz em tinta, foco em tinta. Ganha o botão Visto. Depois de visto, a linha apaga e o texto da situação fica em amarelo.
- Sem escolha, o passe mostra a primeira linha acesa (ou a primeira linha). Com escolha, o passe não troca de item embaixo de quem está agindo.

### Navegação (Moldura)
Barra do topo em tinta com a marca, a navegação principal, a busca rápida e a conta: o nome, que leva a Minha conta, e "Sair". A busca vai para `/acervo?busca=`, mas um código inteiro (`PAT-000123`, digitado ou vindo do leitor) abre o item direto e limpa o campo para a próxima leitura.
- Links da navegação: texto 2, hover texto, ativo (`aria-current="page"`) com sublinhado de 2px em azul e peso 600. A marca e o nome da conta ficam em texto.
- O menu mostra só o que o papel pode: o gestor vê Hoje, Acervo, Movimentos, Pessoas e Valores; o colaborador, Acervo e Meus itens. As rotas do gestor ficam dentro de `SoGestor`. Um sexto link não cabe em 375px: antes de somar, junte telas.
- "Pular para o conteúdo" fica fora da tela até receber foco.

### Peças das telas de lista (`componentes/`)
Uma tela nova começa por elas:
- **`Tabela`:** recebe a consulta e desenha a linha de cada item; cuida do carregando, do erro, do vazio, das páginas na URL e da atualização que falhou.
- **`Sinal`:** a situação com a luz ao lado; `SinalDoItem` já traduz a situação do item. Tons: `livre`, `marcado`, `uso`, `conserto`, `fim` e `atraso`.
- **`Busca`:** o formulário dos filtros, guardados na URL.
- **`Formulario`:** o formulário em linha, com envio único, foco no campo recusado e a recusa da API logo acima dos botões. "Cancelar" não responde enquanto o pedido está a caminho.
- **`DoisToques`:** a ação sem volta fácil. **`Aviso`** e `useRegistro`: a ação de um toque na linha e a frase do que aconteceu, acima da lista.
- **`Desatualizada`:** a atualização falhou, e o que está na tela é o de antes: a frase diz isso, com "Atualizar" ao lado.

### Tabelas e listas
- Tabela: `th` no estilo rótulo, `td` com `border-top` em divisa e `vertical-align: top`; a segunda linha da célula é um `small` em texto menor e cor rótulo. Toda tabela tem `caption` oculta e `scope="col"`.
- Lista (agenda, linha do tempo, minhas reservas): itens com `border-top` em divisa; datas em texto 2 e tabulares; a linha do tempo usa duas colunas (8.5rem para a data).
- Paginação: "Anterior" e "Próxima" em `.botao` com `aria-disabled` nas pontas, e "Página X de Y" no meio, dentro de um `nav` com rótulo.

### Avisos e mensagens
- `.aviso` (texto 2, 2rem de respiro): carregando (`role="status"`), erro de carga (`role="alert"`) e estado vazio, sempre com uma saída ("Ver o acervo inteiro", "pelo acervo").
- `.erro` (erro, 0.875rem): a mensagem da API, com `role="alert"`, logo abaixo do que falhou.
- Mensagem de confirmação: um `<p role="status">` com `min-height` 1.5rem em texto 2, já presente na página antes de receber o texto.

### Padrões de interação

Valem para todas as telas, e as novas seguem os mesmos.

- **Abrir em linha, nunca modal.** Formulário e confirmação abrem no lugar do botão que os chamou: "Reservar para mim" vira o formulário dentro do canhoto do passe; "Cadastrar item" abre o formulário em painel (8px) logo abaixo do cabeçalho; "Cancelar" vira "Confirmar cancelamento" e "Manter". Ao abrir, o foco vai para o primeiro campo ou para o botão de confirmar. Ao desistir, volta para o botão que abriu (`autoFocus` guiado por um estado `desistiu` ou `manteve`).
- **Destrutivo em dois toques.** Cancelar uma reserva e gerar senha nova usam `DoisToques`; a baixa de um item já tem os dois no formulário ("Dar baixa" e "Confirmar baixa"). Registrar retirada ou devolução é um toque só. O primeiro toque troca o botão por "Confirmar …" (principal, com foco) e "Manter"; só o segundo chama a API. O nome do alvo vai em texto oculto no botão.
- **`aria-disabled`, nunca `disabled`, durante o pedido.** Um botão desligado perde o foco no meio do pedido. O handler ignora o clique enquanto `isPending`.
- **Foco depois de uma ação assíncrona.** Ao trocar de rota, o foco vai para o `h1` da tela (Moldura). Com erro de campo, o foco vai para o primeiro `[aria-invalid="true"]`. Quando a ação some com o botão (devolução registrada, reserva cancelada, Visto), o foco vai para um alvo estável: o passe (`aside` com `tabIndex={-1}`), a mensagem de status ou o nome do item na mesma linha. O sucesso de um formulário em linha recebe o foco por ref de callback estável.
- **`role="status"` fora do conteúdo com `key`.** A mensagem de confirmação fica fora do componente que troca de `key` ou sai da lista (fora do passe no Hoje, acima da lista em Meus itens), para continuar lá e ser anunciada quando o conteúdo some.
- **A API manda.** O menu e os botões escondem o que o papel não pode, mas a permissão é do back-end; o erro dele (ProblemDetail, em português) aparece como veio, perto de onde aconteceu. Num formulário, a recusa aparece logo acima dos botões, e a tela se atualiza por trás, porque ela costuma dizer que o item mudou. O formulário vale para o registro de quando abriu: se outra pessoa o encerrar, a API recusa.
- **Estado na URL** quando o resultado pode ser enviado a alguém (busca, filtros, aba e página das listas).
- **Datas curtas.** `18/12, 16:00`; o ano só aparece quando não é o atual (`15/01/2024, 10:20`). Quem cuida disso é o `formato.ts`.

### Movimento

Um momento só: a linha acesa apaga devagar depois do Visto (fundo, cor e borda em 380ms `ease-out`, só na classe `.vista`). Acender e escolher uma linha são instantâneos.

Fora isso, só retorno de hover: cor e borda em 160ms (`--rapido`) com `cubic-bezier(0.16, 1, 0.3, 1)` (`--saida`). Com `prefers-reduced-motion: reduce`, toda transição e animação é desligada.

**Regra do Movimento Único.** Nenhuma tela nova ganha entrada animada, contador que sobe ou carregamento com brilho. Um segundo momento de movimento precisa de um motivo do mesmo tamanho que "alguém viu o atraso".

## Do's and Don'ts

### Do:
- Manter tudo escuro: tinta (#0b0d10) no chão, painel (#151a1f) e painel alto (#1c2127) nos degraus, `color-scheme: dark`.
- Usar o azul (#6cb6ff) no que está ativo: a tela aberta, o link, o botão principal, o item em uso.
- Mostrar toda situação com `Sinal`, a mesma luz em todas as telas.
- Guardar o amarelo (#ffd400) para mudança e atraso, sempre com texto em tinta quando for fundo.
- Deixar a etiqueta como a única área clara (fundo #ffffff).
- Usar Barlow Condensed para números e títulos, Barlow para texto e Red Hat Mono para código patrimonial, placa e número de série.
- Ordenar o que acontece no tempo por horário e mostrar números em tabulares.
- Mostrar o item na mão como passe, com segmentos rotulados, picote e ações no canhoto.
- Usar controles web padrão (`button`, `select`, `input type="datetime-local"`), com 44px de alvo e foco de 2px em texto.
- Abrir formulários e confirmações em linha, confirmar o destrutivo em dois toques e usar `aria-disabled` durante o pedido.
- Escrever em português do Brasil, em frases curtas, como as mensagens da API ("Você só pode reservar para você.").

### Don't:
- **Não** usar cartões de KPI nem gráficos de enfeite no lugar do painel do dia.
- **Não** usar split-flap, jargão de voo ("portão", "embarque imediato") ou animação de letreiro: o painel de embarque é a forma, não o tema.
- **Não** usar o amarelo para destaque, marca ou botão; ele não é cor de ação.
- **Não** somar uma quinta cor, nem colorir categoria, setor ou tipo de movimento: com tudo colorido, o atraso deixa de saltar.
- **Não** usar aço (#6b7178) como cor de texto.
- **Não** abrir modal, nem usar `disabled` em botão de envio.
- **Não** usar sombra projetada ou mais uma área clara.
- **Não** inventar números, clientes ou depoimentos: valores, datas e prazos vêm da API e da Receita.
- **Não** tratar o botão escondido como permissão: quem garante o papel é a API.
