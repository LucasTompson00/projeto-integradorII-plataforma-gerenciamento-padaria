package com.padaria.plataforma_padaria_back.dto;

import java.time.LocalTime;

public record TurnoConfigResponse(
    String turno, LocalTime horaInicio, LocalTime horaFim, Integer limiteEncomendas, Boolean ativo
) {}
