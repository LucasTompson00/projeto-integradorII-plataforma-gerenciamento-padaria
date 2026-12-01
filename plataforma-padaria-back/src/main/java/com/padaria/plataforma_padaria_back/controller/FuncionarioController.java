package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.AlterarSenhaRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilFuncionarioRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilFuncionarioResponse;
import com.padaria.plataforma_padaria_back.service.PerfilService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/funcionarios")
public class FuncionarioController {
    private final PerfilService perfilService;

    public FuncionarioController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping("/me")
    public PerfilFuncionarioResponse perfil(@AuthenticationPrincipal Jwt jwt) {
        return perfilService.perfilFuncionario(userId(jwt));
    }

    @PutMapping("/me")
    public PerfilFuncionarioResponse atualizar(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody PerfilFuncionarioRequest request) {
        return perfilService.atualizarFuncionario(userId(jwt), request);
    }

    @PutMapping("/me/senha")
    public void alterarSenha(@AuthenticationPrincipal Jwt jwt,
                             @Valid @RequestBody AlterarSenhaRequest request) {
        perfilService.alterarSenhaFuncionario(userId(jwt), request);
    }

    private Long userId(Jwt jwt) {
        return ((Number) jwt.getClaim("userId")).longValue();
    }
}
