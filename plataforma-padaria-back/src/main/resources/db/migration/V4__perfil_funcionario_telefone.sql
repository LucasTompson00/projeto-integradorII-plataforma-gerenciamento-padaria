-- Permite que o funcionário mantenha seus dados de contato no próprio perfil.
ALTER TABLE funcionario
    ADD COLUMN telefone VARCHAR(30);
