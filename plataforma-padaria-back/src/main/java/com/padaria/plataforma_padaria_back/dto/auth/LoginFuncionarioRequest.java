package com.padaria.plataforma_padaria_back.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginFuncionarioRequest(
    @NotBlank @Size(max = 60) String usuario,
    @NotBlank @Size(min = 8, max = 72) String senha
) {}
