package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.auth.*;
import com.padaria.plataforma_padaria_back.service.AuthService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/clientes")
    public ResponseEntity<ClienteCadastroResponse> cadastrar(@Valid @RequestBody ClienteCadastroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.cadastrarCliente(request));
    }

    @PostMapping("/login/cliente")
    public AuthResponse loginCliente(@Valid @RequestBody LoginClienteRequest request) { return authService.loginCliente(request); }

    @PostMapping("/login/funcionario")
    public AuthResponse loginFuncionario(@Valid @RequestBody LoginFuncionarioRequest request) { return authService.loginFuncionario(request); }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("id", jwt.getClaim("userId"), "nome", jwt.getClaimAsString("nome"),
            "identificador", jwt.getClaimAsString("identificador"), "tipo", jwt.getClaimAsString("role"));
    }
}
