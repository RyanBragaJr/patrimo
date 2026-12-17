-- V4: a vida útil e o valor residual de cada categoria, para a depreciação

-- Os valores iniciais vêm da Receita: IN RFB 1.700/2017, Anexo III, conferido na visão "Vigente" em 17/12/2026.
-- A tabela não tem valor residual (a depreciação acumulada vai até o custo), então o residual começa em 0%.
-- Os dois ficam editáveis por categoria (PUT /api/categorias/{id}/depreciacao).
ALTER TABLE categoria
    ADD COLUMN vida_util_meses    integer      NOT NULL DEFAULT 60 CHECK (vida_util_meses BETWEEN 1 AND 600),
    ADD COLUMN valor_residual_pct numeric(5,2) NOT NULL DEFAULT 0  CHECK (valor_residual_pct BETWEEN 0 AND 100);

-- 5 anos (60 meses, 20% ao ano), o padrão acima: Notebook (NCM 8471), Celular (8517) e Carro (8703).
-- A TV (8528) não tem linha na tabela: ficou com 5 anos, como os outros eletrônicos (escolha 3 do Ryan).

-- 10 anos (120 meses, 10% ao ano): Impressora (8443), Móveis (9403) e Eletrodoméstico (8418, a geladeira)
UPDATE categoria SET vida_util_meses = 120 WHERE nome IN ('Impressora', 'Móveis', 'Eletrodoméstico');

-- 4 anos (48 meses, 25% ao ano): Moto (8711)
UPDATE categoria SET vida_util_meses = 48 WHERE nome = 'Moto';
