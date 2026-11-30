package com.padaria.plataforma_padaria_back.dto;

import com.padaria.plataforma_padaria_back.model.enums.StatusPedido;
import jakarta.validation.constraints.NotNull;

public record AtualizarStatusPedidoRequest(@NotNull StatusPedido status, String observacao) {}
