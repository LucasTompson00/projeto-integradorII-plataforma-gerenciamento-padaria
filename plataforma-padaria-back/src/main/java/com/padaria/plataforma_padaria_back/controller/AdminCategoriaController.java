package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.CategoriaRequest;
import com.padaria.plataforma_padaria_back.dto.CategoriaResponse;
import com.padaria.plataforma_padaria_back.service.CategoriaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/categorias")
public class AdminCategoriaController {
    private final CategoriaService service;
    public AdminCategoriaController(CategoriaService service) { this.service=service; }
    @GetMapping public List<CategoriaResponse> listar() { return service.listarTodas(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public CategoriaResponse criar(@Valid @RequestBody CategoriaRequest r) { return service.salvar(null,r); }
    @PutMapping("/{id}") public CategoriaResponse atualizar(@PathVariable Long id,@Valid @RequestBody CategoriaRequest r) { return service.salvar(id,r); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void excluir(@PathVariable Long id) { service.desativar(id); }
}
