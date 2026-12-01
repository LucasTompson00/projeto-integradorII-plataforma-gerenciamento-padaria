package com.padaria.plataforma_padaria_back.config;

import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdministradorInicialConfig implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdministradorInicialConfig.class);
    private final FuncionarioRepository repository;
    private final PasswordEncoder encoder;
    private final String nome;
    private final String usuario;
    private final String senha;

    public AdministradorInicialConfig(FuncionarioRepository repository, PasswordEncoder encoder,
        @Value("${APP_ADMIN_NOME:}") String nome,
        @Value("${APP_ADMIN_USUARIO:}") String usuario,
        @Value("${APP_ADMIN_SENHA:}") String senha) {
        this.repository = repository;
        this.encoder = encoder;
        this.nome = nome;
        this.usuario = usuario;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            log.info("Já existe funcionário cadastrado. A configuração do administrador inicial foi ignorada para preservar as alterações de perfil e senha.");
            return;
        }

        if (usuario == null || usuario.isBlank() || senha == null || senha.length() < 8) {
            log.warn("Administrador inicial não configurado. Defina APP_ADMIN_USUARIO e APP_ADMIN_SENHA no .env.");
            return;
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            log.error("A senha do administrador inicial ultrapassa o limite de 72 bytes UTF-8. O usuário inicial não foi criado.");
            return;
        }
        if (usuario.trim().length() > 60 || (nome != null && nome.trim().length() > 120)) {
            log.error("Nome ou usuário do administrador inicial excede o limite permitido. O usuário inicial não foi criado.");
            return;
        }

        Funcionario funcionario = new Funcionario();
        funcionario.setNome(nome == null || nome.isBlank() ? "Administrador da Padaria" : nome.trim());
        funcionario.setUsuario(usuario.trim());
        funcionario.setSenhaHash(encoder.encode(senha));
        funcionario.setAtivo(true);
        funcionario.setAdministrador(true);
        repository.save(funcionario);
        log.info("Conta administrativa inicial criada. Usuário: {}", usuario.trim());
    }
}
