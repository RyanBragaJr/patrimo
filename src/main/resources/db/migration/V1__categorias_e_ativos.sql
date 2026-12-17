-- V1: o cadastro do patrimônio (categorias e ativos)

CREATE TABLE categoria (
    id          bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome        varchar(60) NOT NULL UNIQUE,
    exige_placa boolean     NOT NULL DEFAULT false
);

INSERT INTO categoria (nome, exige_placa) VALUES
    ('Notebook', false),
    ('Celular', false),
    ('TV', false),
    ('Impressora', false),
    ('Móveis', false),
    ('Eletrodoméstico', false),
    ('Carro', true),
    ('Moto', true);

-- O código patrimonial (o que vai impresso na etiqueta) tem uma sequência só dele, separada do id:
-- a etiqueta colada no item nunca muda, mesmo que os ids internos mudem numa migração de dados.
-- shortcut: o MAXVALUE limita a 999.999 ativos (o lpad cortaria o 7º dígito e repetiria códigos); para passar disso, aumente os dois.
CREATE SEQUENCE ativo_codigo_seq MAXVALUE 999999;

CREATE TABLE ativo (
    id              bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo          varchar(10)   NOT NULL UNIQUE
                    DEFAULT 'PAT-' || lpad(nextval('ativo_codigo_seq')::text, 6, '0'),
    nome            varchar(120)  NOT NULL,
    categoria_id    bigint        NOT NULL REFERENCES categoria (id),
    marca           varchar(60),
    modelo          varchar(60),
    numero_serie    varchar(80),
    placa           varchar(7)    UNIQUE,
    data_aquisicao  date          NOT NULL,
    valor_aquisicao numeric(14,2) NOT NULL CHECK (valor_aquisicao >= 0),
    status          varchar(20)   NOT NULL DEFAULT 'DISPONIVEL'
                    CHECK (status IN ('DISPONIVEL', 'EM_USO', 'EM_MANUTENCAO', 'BAIXADO')),
    localizacao     varchar(120),
    version         bigint        NOT NULL DEFAULT 0,
    criado_em       timestamptz   NOT NULL DEFAULT now()
);

CREATE INDEX ativo_categoria_idx ON ativo (categoria_id);
CREATE INDEX ativo_status_idx ON ativo (status);
