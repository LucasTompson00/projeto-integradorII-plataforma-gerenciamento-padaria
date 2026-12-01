package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record FuncionarioCadastroRequest(
    @NotBlank(message = "Informe o nome do funcionário.")
    @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres.")
    String nome,

    @NotBlank(message = "Informe o usuário de acesso.")
    @Size(min = 3, max = 60, message = "O usuário deve ter entre 3 e 60 caracteres.")
    @Pattern(regexp = "[A-Za-z0-9._-]{3,60}", message = "Use apenas letras, números, ponto, hífen e underline no usuário.")
    String usuario,

    @NotBlank(message = "Informe uma senha.")
    @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
    String senha,

    @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres.")
    @Pattern(regexp = "^$|^(?=.*\\d)[0-9()+.\\-\\s]{8,30}$", message = "Informe um telefone válido.")
    String telefone
) {}
