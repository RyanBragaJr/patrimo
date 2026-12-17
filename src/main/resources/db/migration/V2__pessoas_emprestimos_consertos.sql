-- V2: quem pega os itens, os empréstimos, os consertos e a baixa

CREATE TABLE pessoa (
    id    bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome  varchar(120) NOT NULL,
    email varchar(160) NOT NULL UNIQUE, -- o serviço grava em minúsculas, então o UNIQUE vale sem diferença de caixa
    setor varchar(60)
);

CREATE TABLE emprestimo (
    id                   bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ativo_id             bigint       NOT NULL REFERENCES ativo (id),
    pessoa_id            bigint       NOT NULL REFERENCES pessoa (id),
    retirado_em          timestamptz  NOT NULL,
    devolucao_prevista   date,        -- vazia: fica com a pessoa sem data para voltar
    devolvido_em         timestamptz,
    observacao           varchar(500),
    observacao_devolucao varchar(500),
    CHECK (devolvido_em IS NULL OR devolvido_em >= retirado_em)
);

-- Só um empréstimo aberto por item. Se dois pedidos chegarem no mesmo instante, o banco barra o segundo.
CREATE UNIQUE INDEX emprestimo_aberto_uk ON emprestimo (ativo_id) WHERE devolvido_em IS NULL;
CREATE INDEX emprestimo_ativo_idx ON emprestimo (ativo_id);
CREATE INDEX emprestimo_pessoa_idx ON emprestimo (pessoa_id);

CREATE TABLE manutencao (
    id         bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ativo_id   bigint        NOT NULL REFERENCES ativo (id),
    aberta_em  timestamptz   NOT NULL,
    problema   varchar(500)  NOT NULL,
    fornecedor varchar(120),
    fechada_em timestamptz,
    resultado  varchar(20)   CHECK (resultado IN ('CONSERTADO', 'SEM_CONSERTO')),
    custo      numeric(14,2) CHECK (custo >= 0),
    -- Conserto fechado tem resultado; aberto, não
    CHECK ((fechada_em IS NULL) = (resultado IS NULL)),
    CHECK (fechada_em IS NULL OR fechada_em >= aberta_em)
);

-- Também só um conserto aberto por item
CREATE UNIQUE INDEX manutencao_aberta_uk ON manutencao (ativo_id) WHERE fechada_em IS NULL;
CREATE INDEX manutencao_ativo_idx ON manutencao (ativo_id);

-- A baixa é definitiva (escolha do Ryan), então mora no próprio ativo: não precisa de tabela com histórico de baixas
ALTER TABLE ativo
    ADD COLUMN baixado_em       timestamptz,
    ADD COLUMN motivo_baixa     varchar(20)
               CHECK (motivo_baixa IN ('VENDA', 'DESCARTE', 'PERDA', 'ROUBO', 'SEM_CONSERTO')),
    ADD COLUMN observacao_baixa varchar(500),
    -- Item baixado tem data e motivo; os outros, nenhum dos dois
    ADD CONSTRAINT ativo_baixa_ck CHECK (
        (status = 'BAIXADO') = (baixado_em IS NOT NULL)
        AND (baixado_em IS NULL) = (motivo_baixa IS NULL));
