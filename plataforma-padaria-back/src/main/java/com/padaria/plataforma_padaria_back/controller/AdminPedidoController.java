package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.*;
import com.padaria.plataforma_padaria_back.service.PedidoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/pedidos")
public class AdminPedidoController {
    private final PedidoService service;
    public AdminPedidoController(PedidoService service) { this.service=service; }
    @GetMapping public List<PedidoResponse> listar() { return service.listarTodos(); }
    @PatchMapping("/{id}/status") public PedidoResponse status(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody AtualizarStatusPedidoRequest r) { return service.atualizarStatus(id,r.status(),r.observacao(),((Number)jwt.getClaim("userId")).longValue()); }
    @GetMapping("/solicitacoes") public List<SolicitacaoPedidoResponse> solicitacoes() { return service.listarSolicitacoes(); }
    @PatchMapping("/solicitacoes/{id}") public SolicitacaoPedidoResponse responder(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody RespostaSolicitacaoRequest r) { return service.responderSolicitacao(id,r,((Number)jwt.getClaim("userId")).longValue()); }
}
