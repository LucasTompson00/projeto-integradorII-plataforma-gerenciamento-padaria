package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.NotificacaoResponse;
import com.padaria.plataforma_padaria_back.service.NotificacaoService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {
    private final NotificacaoService service;
    public NotificacaoController(NotificacaoService service) { this.service = service; }

    @GetMapping
    public List<NotificacaoResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return service.listar(jwt.getClaimAsString("role"), userId(jwt));
    }

    @PatchMapping("/{id}/lida")
    public NotificacaoResponse marcarComoLida(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.marcarComoLida(id, jwt.getClaimAsString("role"), userId(jwt));
    }

    @PatchMapping("/lidas")
    public Map<String, Integer> marcarTodasComoLidas(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("atualizadas", service.marcarTodasComoLidas(jwt.getClaimAsString("role"), userId(jwt)));
    }

    private Long userId(Jwt jwt) { return ((Number) jwt.getClaim("userId")).longValue(); }
}
