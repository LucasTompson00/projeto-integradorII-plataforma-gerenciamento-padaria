package com.padaria.plataforma_padaria_back.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MovimentacaoEstoqueResponse(
    Long id, Long produtoId, String produto, String tipo, BigDecimal quantidade,
    BigDecimal saldoAnterior, BigDecimal saldoPosterior, String observacao, OffsetDateTime criadaEm
) {}
