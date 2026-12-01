package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.auth.*;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.Cliente;
import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.ClienteRepository;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import com.padaria.plataforma_padaria_back.security.JwtService;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(ClienteRepository clientes, FuncionarioRepository funcionarios, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.clientes = clientes; this.funcionarios = funcionarios; this.passwordEncoder = passwordEncoder; this.jwtService = jwtService;
    }

    @Transactional
    public ClienteCadastroResponse cadastrarCliente(ClienteCadastroRequest request) {
        String email = request.email().trim().toLowerCase();
        if (clientes.existsByEmailIgnoreCase(email)) throw new RegraNegocioException("Este e-mail já está cadastrado.", HttpStatus.CONFLICT);
        if (request.senha().getBytes(StandardCharsets.UTF_8).length > 72) throw new RegraNegocioException("A senha não pode ultrapassar 72 bytes UTF-8.", HttpStatus.BAD_REQUEST);
        Cliente cliente = new Cliente();
        cliente.setNome(request.nome().trim());
        cliente.setEmail(email);
        cliente.setSenhaHash(passwordEncoder.encode(request.senha()));
        cliente.setTelefone(request.telefone() == null || request.telefone().isBlank() ? null : request.telefone().trim());
        cliente.setAtivo(true);
        cliente = clientes.save(cliente);
        return new ClienteCadastroResponse(cliente.getId(), cliente.getNome(), cliente.getEmail(), "Cadastro realizado com sucesso.");
    }

    @Transactional(readOnly = true)
    public AuthResponse loginCliente(LoginClienteRequest request) {
        Cliente cliente = clientes.findByEmailIgnoreCase(request.email().trim())
            .filter(Cliente::getAtivo)
            .orElseThrow(() -> new RegraNegocioException("E-mail ou senha inválidos.", HttpStatus.UNAUTHORIZED));
        if (!passwordEncoder.matches(request.senha(), cliente.getSenhaHash())) throw new RegraNegocioException("E-mail ou senha inválidos.", HttpStatus.UNAUTHORIZED);
        String token = jwtService.gerarToken(cliente.getId(), cliente.getNome(), cliente.getEmail(), "CLIENTE");
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), new UsuarioAutenticadoResponse(cliente.getId(), cliente.getNome(), cliente.getEmail(), null, cliente.getTelefone(), "CLIENTE", false));
    }

    @Transactional(readOnly = true)
    public AuthResponse loginFuncionario(LoginFuncionarioRequest request) {
        Funcionario funcionario = funcionarios.findByUsuarioIgnoreCase(request.usuario().trim())
            .filter(Funcionario::getAtivo)
            .orElseThrow(() -> new RegraNegocioException("Usuário ou senha inválidos.", HttpStatus.UNAUTHORIZED));
        if (!passwordEncoder.matches(request.senha(), funcionario.getSenhaHash())) throw new RegraNegocioException("Usuário ou senha inválidos.", HttpStatus.UNAUTHORIZED);
        boolean administrador = Boolean.TRUE.equals(funcionario.getAdministrador());
        String role = administrador ? "ADMINISTRADOR" : "FUNCIONARIO";
        String token = jwtService.gerarToken(funcionario.getId(), funcionario.getNome(), funcionario.getUsuario(), role);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), new UsuarioAutenticadoResponse(funcionario.getId(), funcionario.getNome(), null, funcionario.getUsuario(), funcionario.getTelefone(), "FUNCIONARIO", administrador));
    }
}
