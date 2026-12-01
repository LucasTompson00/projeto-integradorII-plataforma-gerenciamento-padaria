package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PerfilClienteRequest(
    @NotBlank(message = "Informe seu nome.")
    @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres.")
    String nome,

    @NotBlank(message = "Informe seu e-mail.")
    @Email(message = "Informe um e-mail válido.")
    @Size(max = 254, message = "O e-mail deve ter no máximo 254 caracteres.")
    String email,

    @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres.")
    @Pattern(regexp = "^$|^(?=.*\\d)[0-9()+.\\-\\s]{8,30}$", message = "Informe um telefone válido.")
    String telefone
) {}
