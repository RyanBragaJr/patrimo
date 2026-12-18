-- V6: mais categorias, com o que uma empresa costuma ter (de 8 para 23)

-- A vida útil vem do mesmo Anexo III da IN RFB 1.700/2017 que a V4, conferido na visão "Vigente" em 17/12/2026.
-- O valor residual começa em 0%, como nas outras. Os dois continuam editáveis por categoria.
-- Cafeteira entra em Eletrodoméstico; cadeira e mesa já são Móveis.
INSERT INTO categoria (nome, exige_placa, vida_util_meses) VALUES
    -- Informática
    ('Desktop', false, 60),              -- 8471, 5 anos
    ('Monitor', false, 60),              -- 8528 não tem linha: 5 anos, como a TV (escolha 3 do Ryan)
    ('Tablet', false, 60),               -- 8471
    ('Servidor', false, 60),             -- 8471
    ('Equipamento de rede', false, 60),  -- 8517 (switch, roteador), 5 anos
    -- Escritório
    ('Projetor', false, 60),             -- 8528, sem linha: 5 anos, como a TV
    ('Ar-condicionado', false, 120),     -- 8415, 10 anos
    ('Bebedouro', false, 120),           -- 8418, 10 anos
    -- Frota pesada
    ('Caminhão', true, 48),              -- 8704, 4 anos
    ('Van e ônibus', true, 48),          -- 8702 (10 lugares ou mais), 4 anos; uma van menor é Carro (8703)
    ('Empilhadeira', false, 120),        -- 8427, 10 anos; não roda na rua, então não tem placa
    -- Ferramentas e equipamentos
    ('Ferramenta elétrica', false, 60),  -- 8508: a tabela ainda usa o código antigo da furadeira elétrica, 5 anos
    ('Gerador', false, 120),             -- 8502, 10 anos
    ('Câmera', false, 60),               -- 8525 (a digital), 5 anos; a 9006, de 10 anos, é a câmera de filme
    ('Áudio e vídeo', false, 60);        -- 8518 não tem linha: 5 anos, como a TV
