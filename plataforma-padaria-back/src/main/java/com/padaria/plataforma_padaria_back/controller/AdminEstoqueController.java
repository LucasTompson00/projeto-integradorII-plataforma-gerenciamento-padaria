package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.MovimentacaoEstoqueResponse;
import com.padaria.plataforma_padaria_back.service.ProdutoService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/estoque")
public class AdminEstoqueController {
    private final ProdutoService service;
    public AdminEstoqueController(ProdutoService service) { this.service = service; }
    @GetMapping("/movimentacoes")
    public List<MovimentacaoEstoqueResponse> movimentacoes() { return service.listarMovimentacoes(); }
}
