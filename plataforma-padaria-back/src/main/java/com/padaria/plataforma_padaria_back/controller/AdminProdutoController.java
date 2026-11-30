package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.*;
import com.padaria.plataforma_padaria_back.service.ProdutoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/produtos")
public class AdminProdutoController {
    private final ProdutoService service;
    public AdminProdutoController(ProdutoService service) { this.service = service; }
    @GetMapping public List<ProdutoResponse> listar() { return service.listarTodos(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ProdutoResponse criar(@Valid @RequestBody ProdutoRequest r, @AuthenticationPrincipal Jwt jwt) { return service.criar(r, ((Number) jwt.getClaim("userId")).longValue()); }
    @PutMapping("/{id}") public ProdutoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ProdutoRequest r) { return service.atualizar(id, r); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void excluir(@PathVariable Long id) { service.desativar(id); }
    @PostMapping("/{id}/estoque") public ProdutoResponse movimentar(@PathVariable Long id, @Valid @RequestBody MovimentacaoEstoqueRequest r, @AuthenticationPrincipal Jwt jwt) { return service.movimentar(id, r, ((Number) jwt.getClaim("userId")).longValue()); }
}
