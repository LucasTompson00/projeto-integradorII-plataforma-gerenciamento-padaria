package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.CategoriaResponse;
import com.padaria.plataforma_padaria_back.service.CategoriaService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {
    private final CategoriaService service;
    public CategoriaController(CategoriaService service) { this.service=service; }
    @GetMapping public List<CategoriaResponse> listar() { return service.listarAtivas(); }
}
