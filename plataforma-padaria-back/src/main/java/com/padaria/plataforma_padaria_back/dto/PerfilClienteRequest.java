package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PerfilClienteRequest(@NotBlank @Size(max = 120) String nome,
    @NotBlank @Email @Size(max = 254) String email, @Size(max = 30) String telefone) {}
