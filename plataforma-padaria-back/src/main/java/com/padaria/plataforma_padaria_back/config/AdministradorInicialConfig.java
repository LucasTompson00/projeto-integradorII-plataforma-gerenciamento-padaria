package com.padaria.plataforma_padaria_back.config;

import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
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
    private final String nome, usuario, senha;

    public AdministradorInicialConfig(FuncionarioRepository repository, PasswordEncoder encoder,
        @Value("${APP_ADMIN_NOME:}") String nome, @Value("${APP_ADMIN_USUARIO:}") String usuario,
        @Value("${APP_ADMIN_SENHA:}") String senha) {
        this.repository = repository; this.encoder = encoder; this.nome = nome; this.usuario = usuario; this.senha = senha;
    }

    @Override public void run(ApplicationArguments args) {
        if (usuario == null || usuario.isBlank() || senha == null || senha.length() < 8) {
            log.warn("Administrador inicial não configurado. Defina APP_ADMIN_USUARIO e APP_ADMIN_SENHA no .env.");
            return;
        }
        Funcionario funcionario = repository.findByUsuarioIgnoreCase(usuario.trim()).orElseGet(Funcionario::new);
        boolean novo = funcionario.getId() == null;
        funcionario.setNome(nome == null || nome.isBlank() ? "Administrador da Padaria" : nome.trim());
        funcionario.setUsuario(usuario.trim());
        funcionario.setSenhaHash(encoder.encode(senha));
        funcionario.setAtivo(true);
        repository.save(funcionario);
        log.info("Conta administrativa de configuração {}. Usuário: {}", novo ? "criada" : "sincronizada", usuario.trim());
    }
}
