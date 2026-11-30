package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.*;
import com.padaria.plataforma_padaria_back.service.PedidoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {
    private final PedidoService service;
    public PedidoController(PedidoService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public PedidoResponse criar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PedidoCreateRequest r) { return service.criar(userId(jwt),r); }
    @GetMapping("/meus") public List<PedidoResponse> meus(@AuthenticationPrincipal Jwt jwt) { return service.listarCliente(userId(jwt)); }
    @PostMapping("/{id}/solicitacoes") @ResponseStatus(HttpStatus.CREATED)
    public SolicitacaoPedidoResponse solicitar(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody SolicitacaoPedidoRequest r) { return service.criarSolicitacao(id,userId(jwt),r); }
    private Long userId(Jwt jwt) { return ((Number)jwt.getClaim("userId")).longValue(); }
}
