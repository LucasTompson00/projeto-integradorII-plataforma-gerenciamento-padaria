package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

public record TurnoConfigRequest(
    @NotNull LocalTime horaInicio,
    @NotNull LocalTime horaFim,
    @NotNull @Min(1) Integer limiteEncomendas,
    @NotNull Boolean ativo
) {}
