package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.AlterarSenhaRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilClienteRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilClienteResponse;
import com.padaria.plataforma_padaria_back.service.PerfilService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {
    private final PerfilService perfilService;

    public ClienteController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping("/me")
    public PerfilClienteResponse perfil(@AuthenticationPrincipal Jwt jwt) {
        return perfilService.perfilCliente(userId(jwt));
    }

    @PutMapping("/me")
    public PerfilClienteResponse atualizar(@AuthenticationPrincipal Jwt jwt,
                                           @Valid @RequestBody PerfilClienteRequest request) {
        return perfilService.atualizarCliente(userId(jwt), request);
    }

    @PutMapping("/me/senha")
    public void alterarSenha(@AuthenticationPrincipal Jwt jwt,
                             @Valid @RequestBody AlterarSenhaRequest request) {
        perfilService.alterarSenhaCliente(userId(jwt), request);
    }

    private Long userId(Jwt jwt) {
        return ((Number) jwt.getClaim("userId")).longValue();
    }
}
