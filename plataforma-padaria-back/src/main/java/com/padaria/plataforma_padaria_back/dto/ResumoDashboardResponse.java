package com.padaria.plataforma_padaria_back.dto;

import java.math.BigDecimal;

public record ResumoDashboardResponse(long pedidosPendentes, long pedidosRecebidos,
    long produtosAtivos, long produtosEstoqueBaixo, BigDecimal vendasDoDia) {}
