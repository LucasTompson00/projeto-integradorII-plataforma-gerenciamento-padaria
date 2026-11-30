package com.padaria.plataforma_padaria_back.dto;

import com.padaria.plataforma_padaria_back.model.enums.TipoSolicitacaoPedido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SolicitacaoPedidoRequest(@NotNull TipoSolicitacaoPedido tipo, @NotBlank @Size(max = 2000) String mensagem) {}
