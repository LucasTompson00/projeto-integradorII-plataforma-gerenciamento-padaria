package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.TurnoConfigRequest;
import com.padaria.plataforma_padaria_back.dto.TurnoConfigResponse;
import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import com.padaria.plataforma_padaria_back.service.TurnoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/turnos")
public class AdminTurnoController {
    private final TurnoService service;

    public AdminTurnoController(TurnoService service) { this.service = service; }

    @GetMapping
    public List<TurnoConfigResponse> listar() { return service.listarConfiguracoes(); }

    @PutMapping("/{turno}")
    public TurnoConfigResponse atualizar(@PathVariable TurnoEncomenda turno, @Valid @RequestBody TurnoConfigRequest request) {
        return service.atualizarConfiguracao(turno, request);
    }
}
