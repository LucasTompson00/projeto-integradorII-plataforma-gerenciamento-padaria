package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.TurnoDisponibilidadeResponse;
import com.padaria.plataforma_padaria_back.service.TurnoService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/turnos")
public class TurnoController {
    private final TurnoService service;

    public TurnoController(TurnoService service) { this.service = service; }

    @GetMapping("/disponibilidade")
    public List<TurnoDisponibilidadeResponse> disponibilidade(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.disponibilidade(data);
    }
}
