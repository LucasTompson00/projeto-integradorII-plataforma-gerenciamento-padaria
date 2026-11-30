package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.ProdutoResponse;
import com.padaria.plataforma_padaria_back.service.ProdutoService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {
    private final ProdutoService service;
    public ProdutoController(ProdutoService service) { this.service = service; }
    @GetMapping public List<ProdutoResponse> listar() { return service.listarPublicos(); }
}
