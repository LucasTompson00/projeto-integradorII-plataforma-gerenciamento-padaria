package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlterarSenhaRequest(
    @NotBlank(message = "Informe sua senha atual.")
    @Size(max = 72, message = "A senha atual ultrapassa o limite permitido.")
    String senhaAtual,

    @NotBlank(message = "Informe a nova senha.")
    @Size(min = 8, max = 72, message = "A nova senha deve ter entre 8 e 72 caracteres.")
    String novaSenha,

    @NotBlank(message = "Confirme a nova senha.")
    @Size(min = 8, max = 72, message = "A confirmação deve ter entre 8 e 72 caracteres.")
    String confirmacaoNovaSenha
) {}
