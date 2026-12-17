-- V3: reservas sem conflito

-- Deixa um índice GiST comparar o id do item (=) junto com o intervalo de tempo (&&), que é o que a trava abaixo precisa
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Item a item (escolha do Ryan): os notebooks da sala de reunião podem ser reserváveis e o notebook do João não.
-- Item reservável só sai por reserva, nunca por empréstimo.
ALTER TABLE ativo ADD COLUMN reservavel boolean NOT NULL DEFAULT false;

CREATE TABLE reserva (
    id                      bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ativo_id                bigint       NOT NULL REFERENCES ativo (id),
    pessoa_id               bigint       NOT NULL REFERENCES pessoa (id),
    inicio                  timestamptz  NOT NULL,
    fim                     timestamptz  NOT NULL,
    -- O fim mais a folga da política, gravado pela aplicação. Não dá para calcular fim + interval dentro da constraint:
    -- o Postgres só aceita expressões imutáveis ali, e somar um intervalo a um timestamptz depende do fuso.
    -- De quebra, se a folga da política mudar, as reservas antigas mantêm a folga com que foram feitas.
    bloqueado_ate           timestamptz  NOT NULL,
    status                  varchar(20)  NOT NULL DEFAULT 'ATIVA'
                            CHECK (status IN ('ATIVA', 'CONCLUIDA', 'CANCELADA')),
    observacao              varchar(500),
    retirada_em             timestamptz,
    encerrada_em            timestamptz,
    observacao_encerramento varchar(500),
    version                 bigint       NOT NULL DEFAULT 0,
    CHECK (fim > inicio),
    CHECK (bloqueado_ate >= fim),
    CONSTRAINT reserva_encerramento_ck CHECK ((status = 'ATIVA') = (encerrada_em IS NULL)),
    -- Só se devolve (conclui) o que foi retirado, e só se cancela o que não foi
    CONSTRAINT reserva_retirada_ck CHECK (
        (status <> 'CONCLUIDA' OR retirada_em IS NOT NULL) AND (status <> 'CANCELADA' OR retirada_em IS NULL)),
    -- A trava contra a reserva dupla: duas reservas ativas do mesmo item não podem se sobrepor, contando a folga.
    -- O intervalo é [inicio, bloqueado_ate): quem libera às 12:30 não colide com quem começa às 12:30.
    -- Mesmo que dois pedidos passem juntos pela checagem do Java, o banco recusa o segundo (erro 23P01).
    CONSTRAINT reserva_sem_conflito EXCLUDE USING gist (
        ativo_id WITH =,
        tstzrange(inicio, bloqueado_ate) WITH &&
    ) WHERE (status = 'ATIVA')
);

-- O índice da trava só cobre as ativas; o histórico e as chaves estrangeiras precisam destes
CREATE INDEX reserva_ativo_idx ON reserva (ativo_id);
CREATE INDEX reserva_pessoa_idx ON reserva (pessoa_id);
