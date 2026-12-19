-- A empresa fictícia da demonstração (compose.demo.yaml). Fica fora do jar: uma instalação de verdade nunca a carrega.
-- Precisa de um banco vazio. Os horários são calculados a partir de agora, para o painel do dia ter o que mostrar a
-- qualquer hora. Os e-mails terminam em .example, um final reservado que não existe: nenhum aviso chega a alguém de verdade.

SET LOCAL timezone = 'America/Sao_Paulo';
CREATE EXTENSION pgcrypto;

-- O dia de hoje mais tantos dias, numa hora cheia; e agora mais tantos minutos, de 5 em 5
CREATE FUNCTION pg_temp.dia(dias int, hora time) RETURNS timestamptz LANGUAGE sql
    RETURN (current_date + dias + hora)::timestamptz;
CREATE FUNCTION pg_temp.agora(minutos int) RETURNS timestamptz LANGUAGE sql
    RETURN date_bin('5 minutes', now(), timestamptz 'epoch') + make_interval(mins => minutos);

INSERT INTO pessoa (nome, email, setor) VALUES
    ('Helena Duarte', 'helena@empresa.example', 'Patrimônio'),
    ('Bruno Lima', 'bruno@empresa.example', 'Vendas'),
    ('Carla Souza', 'carla@empresa.example', 'Marketing'),
    ('Diego Martins', 'diego@empresa.example', 'Obras'),
    ('Elisa Prado', 'elisa@empresa.example', 'Financeiro'),
    ('Fábio Nunes', 'fabio@empresa.example', 'TI'),
    ('Gabriela Rocha', 'gabriela@empresa.example', 'Marketing'),
    ('Igor Teixeira', 'igor@empresa.example', 'Logística');

-- A senha está no README: ela só abre esta demonstração, que some quando o container para
INSERT INTO usuario (pessoa_id, papel, senha_hash)
SELECT p.id, u.papel, '{bcrypt}' || crypt('patrimo-demonstracao', gen_salt('bf', 10))
FROM (VALUES ('helena', 'GESTOR'), ('bruno', 'COLABORADOR'), ('carla', 'COLABORADOR'), ('diego', 'COLABORADOR')) AS u (email, papel)
JOIN pessoa p ON p.email = u.email || '@empresa.example';

INSERT INTO ativo (nome, categoria_id, marca, modelo, numero_serie, placa, data_aquisicao, valor_aquisicao, localizacao, reservavel, criado_em)
SELECT v.nome, c.id, v.marca, v.modelo, v.serie, v.placa, compra.em, v.valor, v.local, v.reservavel,
       (compra.em + 1 + time '10:00')::timestamptz
FROM (VALUES
    -- Informática
    (1, 'Notebook Dell Latitude 5440', 'Notebook', 'Dell', 'Latitude 5440', 'DEMO-NB-0001', NULL, 14, 5800, 'TI', true),
    (2, 'Notebook Lenovo ThinkPad E14', 'Notebook', 'Lenovo', 'ThinkPad E14', 'DEMO-NB-0002', NULL, 22, 5100, 'Vendas', false),
    (3, 'Notebook Dell Vostro 3520', 'Notebook', 'Dell', 'Vostro 3520', 'DEMO-NB-0003', NULL, 18, 3900, 'TI', false),
    (4, 'MacBook Air M3', 'Notebook', 'Apple', 'Air M3', 'DEMO-NB-0004', NULL, 9, 11200, 'Marketing', false),
    (5, 'Notebook Acer Aspire 5', 'Notebook', 'Acer', 'Aspire 5', 'DEMO-NB-0005', NULL, 31, 3600, 'TI', false),
    (6, 'Notebook HP ProBook 440', 'Notebook', 'HP', 'ProBook 440', 'DEMO-NB-0006', NULL, 26, 4700, 'Financeiro', false),
    (7, 'Desktop Dell OptiPlex 7010', 'Desktop', 'Dell', 'OptiPlex 7010', 'DEMO-PC-0001', NULL, 34, 4300, 'Recepção', false),
    (8, 'Monitor LG UltraWide 29', 'Monitor', 'LG', '29WQ600', 'DEMO-MN-0001', NULL, 20, 1500, 'Financeiro', false),
    (9, 'Monitor Samsung 24', 'Monitor', 'Samsung', 'T350', 'DEMO-MN-0002', NULL, 28, 780, 'TI', false),
    (10, 'Tablet Samsung Galaxy Tab S9', 'Tablet', 'Samsung', 'Galaxy Tab S9', 'DEMO-TB-0001', NULL, 11, 4200, 'Recepção', true),
    (11, 'Celular Samsung Galaxy S24', 'Celular', 'Samsung', 'Galaxy S24', 'DEMO-CL-0001', NULL, 10, 4600, 'Vendas', false),
    (12, 'Celular iPhone 15', 'Celular', 'Apple', 'iPhone 15', 'DEMO-CL-0002', NULL, 12, 5400, 'Marketing', false),
    (13, 'Celular Motorola Moto G84', 'Celular', 'Motorola', 'Moto G84', 'DEMO-CL-0003', NULL, 25, 1400, NULL, false),
    (14, 'Servidor Dell PowerEdge T150', 'Servidor', 'Dell', 'PowerEdge T150', 'DEMO-SV-0001', NULL, 30, 14500, 'Sala de servidores', false),
    (15, 'Switch TP-Link 24 portas', 'Equipamento de rede', 'TP-Link', 'TL-SG1024', 'DEMO-RD-0001', NULL, 30, 890, 'Sala de servidores', false),
    -- Apresentação e eventos
    (16, 'Projetor Epson PowerLite E20', 'Projetor', 'Epson', 'PowerLite E20', 'DEMO-PJ-0001', NULL, 21, 3400, 'Sala de reunião', true),
    (17, 'Câmera Canon EOS R50', 'Câmera', 'Canon', 'EOS R50', 'DEMO-CM-0001', NULL, 16, 6200, 'Estúdio', true),
    (18, 'Caixa de som JBL PartyBox', 'Áudio e vídeo', 'JBL', 'PartyBox 110', 'DEMO-AV-0001', NULL, 13, 2100, 'Estúdio', true),
    (19, 'TV LG 55 polegadas', 'TV', 'LG', '55UR8750', 'DEMO-TV-0001', NULL, 19, 2900, 'Sala de reunião', false),
    -- Frota
    (20, 'Fiat Strada Freedom', 'Carro', 'Fiat', 'Strada Freedom', NULL, 'ABC1D23', 23, 98000, 'Garagem', true),
    (21, 'Fiat Argo Drive', 'Carro', 'Fiat', 'Argo Drive', NULL, 'BRA2E19', 15, 84000, 'Garagem', true),
    (22, 'Honda CG 160 Cargo', 'Moto', 'Honda', 'CG 160 Cargo', NULL, 'AAA1A11', 17, 17500, 'Garagem', true),
    (23, 'Renault Master Minibus', 'Van e ônibus', 'Renault', 'Master Minibus', NULL, 'ZZZ9Z99', 27, 265000, 'Garagem', true),
    (24, 'Empilhadeira Toyota 8FG25', 'Empilhadeira', 'Toyota', '8FG25', 'DEMO-EP-0001', NULL, 40, 142000, 'Galpão', false),
    -- Ferramentas
    (25, 'Furadeira Bosch GSB 13', 'Ferramenta elétrica', 'Bosch', 'GSB 13 RE', 'DEMO-FR-0001', NULL, 12, 420, 'Almoxarifado', false),
    (26, 'Parafusadeira Makita DHP453', 'Ferramenta elétrica', 'Makita', 'DHP453', 'DEMO-FR-0002', NULL, 8, 950, 'Almoxarifado', false),
    (27, 'Gerador Toyama 3,5 kVA', 'Gerador', 'Toyama', 'TG4000', 'DEMO-GR-0001', NULL, 24, 3900, 'Galpão', true),
    -- Escritório
    (28, 'Impressora HP LaserJet M404', 'Impressora', 'HP', 'LaserJet M404', 'DEMO-IM-0001', NULL, 33, 1900, 'Financeiro', false),
    (29, 'Impressora Epson EcoTank L3250', 'Impressora', 'Epson', 'EcoTank L3250', 'DEMO-IM-0002', NULL, 38, 1300, NULL, false),
    (30, 'Ar-condicionado Split 12.000 BTU', 'Ar-condicionado', 'LG', 'Dual Inverter', 'DEMO-AC-0001', NULL, 29, 2800, 'Sala de reunião', false),
    (31, 'Geladeira Consul 340 L', 'Eletrodoméstico', 'Consul', 'CRM39', 'DEMO-ED-0001', NULL, 36, 2700, 'Copa', false),
    (32, 'Bebedouro IBBL FR600', 'Bebedouro', 'IBBL', 'FR600', 'DEMO-BB-0001', NULL, 44, 980, NULL, false),
    (33, 'Mesa de reunião 10 lugares', 'Móveis', NULL, NULL, NULL, NULL, 42, 3200, 'Sala de reunião', false),
    (34, 'Cadeira ergonômica', 'Móveis', 'Flexform', 'Uni', 'DEMO-MV-0001', NULL, 16, 1650, 'Logística', false)
) AS v (ordem, nome, categoria, marca, modelo, serie, placa, meses, valor, local, reservavel)
JOIN categoria c ON c.nome = v.categoria
CROSS JOIN LATERAL (SELECT (current_date - make_interval(months => v.meses))::date AS em) compra
ORDER BY v.ordem;

-- Pelo começo do nome. Um nome errado devolve NULL, e o NOT NULL da tabela para a carga
CREATE FUNCTION pg_temp.item(inicio text) RETURNS bigint LANGUAGE sql
    RETURN (SELECT id FROM ativo WHERE starts_with(nome, inicio));
CREATE FUNCTION pg_temp.pessoa(inicio text) RETURNS bigint LANGUAGE sql
    RETURN (SELECT id FROM pessoa WHERE starts_with(nome, inicio));

INSERT INTO emprestimo (ativo_id, pessoa_id, retirado_em, devolucao_prevista, devolvido_em, observacao, observacao_devolucao) VALUES
    -- Atrasados: o amarelo do painel
    (pg_temp.item('Monitor LG'), pg_temp.pessoa('Elisa'), pg_temp.dia(-12, '09:10'), current_date - 1, NULL, 'Fechamento do mês em casa', NULL),
    (pg_temp.item('Parafusadeira'), pg_temp.pessoa('Diego'), pg_temp.dia(-8, '07:40'), current_date - 3, NULL, NULL, NULL),
    (pg_temp.item('Notebook Dell Vostro'), pg_temp.pessoa('Igor'), pg_temp.dia(-30, '14:00'), current_date - 2, NULL, 'Inventário do galpão', NULL),
    (pg_temp.item('Celular Samsung'), pg_temp.pessoa('Bruno'), pg_temp.dia(-16, '10:20'), current_date - 1, NULL, 'Feira de negócios', NULL),
    -- Vence hoje
    (pg_temp.item('Furadeira'), pg_temp.pessoa('Diego'), pg_temp.dia(-5, '08:05'), current_date, NULL, NULL, NULL),
    -- Em dia, e os que ficam com a pessoa sem data para voltar
    (pg_temp.item('Celular iPhone'), pg_temp.pessoa('Gabriela'), pg_temp.dia(-10, '11:30'), current_date + 20, NULL, 'Cobertura dos eventos do mês', NULL),
    (pg_temp.item('Notebook Lenovo'), pg_temp.pessoa('Bruno'), pg_temp.dia(-210, '09:00'), NULL, NULL, 'Equipamento de trabalho', NULL),
    (pg_temp.item('MacBook'), pg_temp.pessoa('Carla'), pg_temp.dia(-120, '09:30'), NULL, NULL, 'Equipamento de trabalho', NULL),
    (pg_temp.item('Cadeira ergonômica'), pg_temp.pessoa('Igor'), pg_temp.dia(-95, '08:45'), NULL, NULL, NULL, NULL),
    -- Saiu e voltou agora há pouco
    (pg_temp.item('Monitor Samsung'), pg_temp.pessoa('Fábio'), pg_temp.agora(-65), current_date + 15, NULL, NULL, NULL),
    (pg_temp.item('Notebook HP'), pg_temp.pessoa('Elisa'), pg_temp.dia(-6, '13:15'), current_date + 1, pg_temp.agora(-110), NULL, 'Voltou com o carregador'),
    -- Histórico
    (pg_temp.item('Celular Samsung'), pg_temp.pessoa('Gabriela'), pg_temp.dia(-150, '09:00'), current_date - 120, pg_temp.dia(-121, '17:20'), NULL, NULL),
    (pg_temp.item('Furadeira'), pg_temp.pessoa('Igor'), pg_temp.dia(-60, '10:00'), current_date - 55, pg_temp.dia(-54, '09:15'), NULL, 'Faltou a broca de 8 mm'),
    (pg_temp.item('Notebook Acer'), pg_temp.pessoa('Fábio'), pg_temp.dia(-80, '09:00'), NULL, pg_temp.dia(-4, '10:40'), NULL, 'foi para o conserto'),
    (pg_temp.item('Celular Motorola'), pg_temp.pessoa('Igor'), pg_temp.dia(-140, '08:00'), NULL, pg_temp.dia(-70, '18:30'), NULL, 'não voltou (baixa por roubo)'),
    (pg_temp.item('Notebook HP'), pg_temp.pessoa('Carla'), pg_temp.dia(-45, '09:00'), current_date - 30, pg_temp.dia(-31, '16:00'), NULL, NULL);

INSERT INTO manutencao (ativo_id, aberta_em, problema, fornecedor, fechada_em, resultado, custo) VALUES
    (pg_temp.item('Notebook Acer'), pg_temp.dia(-4, '10:40'), 'Não liga: a fonte queimou depois da queda de energia', 'Assistência do Centro', NULL, NULL, NULL),
    (pg_temp.item('Impressora HP'), pg_temp.dia(-90, '09:20'), 'Puxa duas folhas de uma vez', 'Assistência do Centro', pg_temp.dia(-83, '15:00'), 'CONSERTADO', 380),
    (pg_temp.item('Empilhadeira'), pg_temp.dia(-200, '07:30'), 'Vazamento de óleo no mastro', 'Oficina Hidráulica', pg_temp.dia(-190, '11:00'), 'CONSERTADO', 2450),
    (pg_temp.item('Fiat Strada'), pg_temp.dia(-75, '08:00'), 'Revisão dos 30 mil km', 'Concessionária', pg_temp.dia(-74, '17:30'), 'CONSERTADO', 890),
    (pg_temp.item('Impressora Epson'), pg_temp.dia(-45, '14:10'), 'A cabeça de impressão entupiu', 'Assistência do Centro', pg_temp.dia(-40, '10:00'), 'SEM_CONSERTO', NULL);

-- O que o painel mostra agora: 'fim' mais a folga de 30 minutos é o que o banco bloqueia
INSERT INTO reserva (ativo_id, pessoa_id, inicio, fim, bloqueado_ate, status, observacao, retirada_em, encerrada_em, observacao_encerramento)
SELECT r.ativo_id, r.pessoa_id, r.inicio, r.fim, r.fim + interval '30 minutes', r.status, r.observacao, r.retirada_em, r.encerrada_em, r.nota
FROM (VALUES
    -- Começa daqui a pouco
    (pg_temp.item('Projetor'), pg_temp.pessoa('Carla'), pg_temp.agora(10), pg_temp.agora(130), 'ATIVA', 'Apresentação para o cliente', NULL::timestamptz, NULL::timestamptz, NULL),
    -- Está na rua e devia ter voltado
    (pg_temp.item('Câmera'), pg_temp.pessoa('Gabriela'), pg_temp.agora(-300), pg_temp.agora(-40), 'ATIVA', 'Fotos do catálogo', pg_temp.agora(-295), NULL, NULL),
    -- Está na rua, dentro do horário
    (pg_temp.item('Fiat Strada'), pg_temp.pessoa('Diego'), pg_temp.agora(-180), pg_temp.agora(120), 'ATIVA', 'Entrega na obra', pg_temp.agora(-175), NULL, NULL),
    -- Voltou há pouco
    (pg_temp.item('Caixa de som'), pg_temp.pessoa('Igor'), pg_temp.agora(-360), pg_temp.agora(-120), 'CONCLUIDA', 'Integração da equipe', pg_temp.agora(-355), pg_temp.agora(-125), NULL),
    -- Próximos dias
    (pg_temp.item('Gerador'), pg_temp.pessoa('Gabriela'), pg_temp.agora(180), pg_temp.agora(1620), 'ATIVA', 'Evento ao ar livre', NULL, NULL, NULL),
    (pg_temp.item('Notebook Dell Latitude'), pg_temp.pessoa('Bruno'), pg_temp.dia(2, '14:00'), pg_temp.dia(2, '17:00'), 'ATIVA', 'Visita ao cliente', NULL, NULL, NULL),
    (pg_temp.item('Fiat Argo'), pg_temp.pessoa('Igor'), pg_temp.dia(2, '08:00'), pg_temp.dia(2, '18:00'), 'ATIVA', NULL, NULL, NULL, NULL),
    (pg_temp.item('Renault Master'), pg_temp.pessoa('Fábio'), pg_temp.dia(3, '07:00'), pg_temp.dia(4, '19:00'), 'ATIVA', 'Treinamento em outra cidade', NULL, NULL, NULL),
    -- Desistiu antes de retirar
    (pg_temp.item('Honda CG'), pg_temp.pessoa('Bruno'), pg_temp.dia(-2, '09:00'), pg_temp.dia(-2, '12:00'), 'CANCELADA', NULL, NULL, pg_temp.dia(-3, '16:45'), 'Reunião remarcada')
) AS r (ativo_id, pessoa_id, inicio, fim, status, observacao, retirada_em, encerrada_em, nota);

-- As últimas 8 semanas de uso dos itens reserváveis: uma reserva por semana em cada um, revezando as pessoas
INSERT INTO reserva (ativo_id, pessoa_id, inicio, fim, bloqueado_ate, status, retirada_em, encerrada_em)
SELECT a.id, p.id, inicio, inicio + interval '4 hours', inicio + interval '4 hours 30 minutes', 'CONCLUIDA',
       inicio + interval '5 minutes', inicio + interval '3 hours 50 minutes'
FROM (SELECT id, row_number() OVER (ORDER BY id) AS n FROM ativo WHERE reservavel) a
CROSS JOIN generate_series(1, 8) AS semana
CROSS JOIN LATERAL (SELECT pg_temp.dia((-7 * semana - 1 - a.n % 3)::int, '09:00') AS inicio) AS q
JOIN (SELECT id, row_number() OVER (ORDER BY id) AS n FROM pessoa) p ON p.n = 1 + (a.n + semana) % 8;

UPDATE ativo SET status = 'BAIXADO', baixado_em = b.em, motivo_baixa = b.motivo, observacao_baixa = b.observacao
FROM (VALUES
    (pg_temp.item('Impressora Epson'), pg_temp.dia(-40, '10:00'), 'SEM_CONSERTO', NULL),
    (pg_temp.item('Celular Motorola'), pg_temp.dia(-70, '18:30'), 'ROUBO', 'Boletim de ocorrência registrado'),
    (pg_temp.item('Bebedouro'), pg_temp.dia(-20, '15:30'), 'VENDA', 'Trocado por um modelo maior')
) AS b (id, em, motivo, observacao)
WHERE ativo.id = b.id;

-- A situação sai do histórico acima, e não de uma coluna digitada: assim as duas nunca se contradizem
UPDATE ativo SET status = 'EM_MANUTENCAO'
WHERE id IN (SELECT ativo_id FROM manutencao WHERE fechada_em IS NULL);
UPDATE ativo SET status = 'EM_USO'
WHERE id IN (SELECT ativo_id FROM emprestimo WHERE devolvido_em IS NULL
             UNION SELECT ativo_id FROM reserva WHERE status = 'ATIVA' AND retirada_em IS NOT NULL);
