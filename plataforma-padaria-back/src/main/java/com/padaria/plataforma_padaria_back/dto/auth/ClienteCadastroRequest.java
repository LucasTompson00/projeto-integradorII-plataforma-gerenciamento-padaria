package com.padaria.plataforma_padaria_back.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record ClienteCadastroRequest(
    @NotBlank @Size(max = 120) String nome,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(min = 8, max = 72) String senha,
    @Size(max = 30) @Pattern(regexp = "^$|^(?=.*\\d)[0-9()+.\\-\\s]{8,30}$", message = "Informe um telefone válido.") String telefone
) {}
