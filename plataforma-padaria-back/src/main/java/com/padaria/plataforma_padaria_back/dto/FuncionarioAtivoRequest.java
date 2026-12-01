package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.NotNull;

public record FuncionarioAtivoRequest(
    @NotNull(message = "Informe se o funcionário ficará ativo.")
    Boolean ativo
) {}
