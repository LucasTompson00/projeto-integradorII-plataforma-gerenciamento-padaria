-- Diferencia o administrador principal dos demais funcionários.
ALTER TABLE funcionario
    ADD COLUMN administrador BOOLEAN NOT NULL DEFAULT FALSE;

-- Em bancos já utilizados, promove a conta ativa mais antiga (criada pelo .env).
UPDATE funcionario
SET administrador = TRUE
WHERE id = (
    SELECT id
    FROM funcionario
    WHERE ativo = TRUE
    ORDER BY id ASC
    LIMIT 1
);
