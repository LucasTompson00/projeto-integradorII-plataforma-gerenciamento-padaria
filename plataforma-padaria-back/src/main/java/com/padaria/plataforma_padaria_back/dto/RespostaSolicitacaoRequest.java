package com.padaria.plataforma_padaria_back.dto;

import com.padaria.plataforma_padaria_back.model.enums.StatusSolicitacaoPedido;
import jakarta.validation.constraints.NotNull;

public record RespostaSolicitacaoRequest(@NotNull StatusSolicitacaoPedido status, String resposta) {}
