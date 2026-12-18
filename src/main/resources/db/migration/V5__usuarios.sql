-- Fase 5: login e permissões.
-- A senha fica numa tabela à parte, não na pessoa: a pessoa sai em toda resposta de empréstimo e reserva,
-- e assim nunca carrega o hash junto. O login é o e-mail da pessoa, que já é único e gravado em minúsculas.
CREATE TABLE usuario (
    pessoa_id  bigint       PRIMARY KEY REFERENCES pessoa (id),
    senha_hash varchar(100) NOT NULL, -- {bcrypt}$2a$10$... (o prefixo diz o algoritmo, para trocar sem perder as senhas antigas)
    papel      varchar(20)  NOT NULL CHECK (papel IN ('GESTOR', 'COLABORADOR')),
    ativo      boolean      NOT NULL DEFAULT true,
    criado_em  timestamptz  NOT NULL DEFAULT now()
);
