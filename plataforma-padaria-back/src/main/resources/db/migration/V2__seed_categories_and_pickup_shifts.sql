-- Dados iniciais editaveis pela equipe administrativa.
INSERT INTO categoria_produto (nome, descricao) VALUES
    ('Pães', 'Pães e itens de panificação'),
    ('Confeitaria', 'Bolos, doces e sobremesas'),
    ('Salgados', 'Salgados e lanches')
ON CONFLICT DO NOTHING;

-- Horarios e limites iniciais ilustrativos; podem ser ajustados pela padaria.
INSERT INTO config_turno (turno, hora_inicio, hora_fim, limite_encomendas, ativo) VALUES
    ('MANHA', '06:00', '12:00', 40, TRUE),
    ('TARDE', '12:00', '18:00', 40, TRUE),
    ('NOITE', '18:00', '21:00', 25, TRUE)
ON CONFLICT (turno) DO NOTHING;
