package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.auth.*;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.Cliente;
import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.ClienteRepository;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import com.padaria.plataforma_padaria_back.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;

    public AuthController(AuthService authService, ClienteRepository clientes, FuncionarioRepository funcionarios) {
        this.authService = authService;
        this.clientes = clientes;
        this.funcionarios = funcionarios;
    }

    @PostMapping("/clientes")
    public ResponseEntity<ClienteCadastroResponse> cadastrar(@Valid @RequestBody ClienteCadastroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.cadastrarCliente(request));
    }

    @PostMapping("/login/cliente")
    public AuthResponse loginCliente(@Valid @RequestBody LoginClienteRequest request) {
        return authService.loginCliente(request);
    }

    @PostMapping("/login/funcionario")
    public AuthResponse loginFuncionario(@Valid @RequestBody LoginFuncionarioRequest request) {
        return authService.loginFuncionario(request);
    }

    @GetMapping("/me")
    public UsuarioAutenticadoResponse me(@AuthenticationPrincipal Jwt jwt) {
        Long id = ((Number) jwt.getClaim("userId")).longValue();
        String role = jwt.getClaimAsString("role");

        if ("CLIENTE".equals(role)) {
            Cliente cliente = clientes.findById(id).filter(Cliente::getAtivo)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado ou inativo.", HttpStatus.UNAUTHORIZED));
            return new UsuarioAutenticadoResponse(cliente.getId(), cliente.getNome(), cliente.getEmail(),
                null, cliente.getTelefone(), "CLIENTE", false);
        }

        if ("FUNCIONARIO".equals(role) || "ADMINISTRADOR".equals(role)) {
            Funcionario funcionario = funcionarios.findById(id).filter(Funcionario::getAtivo)
                .orElseThrow(() -> new RegraNegocioException("Funcionário não encontrado ou inativo.", HttpStatus.UNAUTHORIZED));
            return new UsuarioAutenticadoResponse(funcionario.getId(), funcionario.getNome(), null,
                funcionario.getUsuario(), funcionario.getTelefone(), "FUNCIONARIO", Boolean.TRUE.equals(funcionario.getAdministrador()));
        }

        throw new RegraNegocioException("Tipo de usuário inválido.", HttpStatus.UNAUTHORIZED);
    }
}
