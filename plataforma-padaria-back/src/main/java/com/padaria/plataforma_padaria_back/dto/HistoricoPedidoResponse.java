package com.padaria.plataforma_padaria_back.dto;

import java.time.OffsetDateTime;

public record HistoricoPedidoResponse(
    String statusAnterior,
    String statusNovo,
    String tipoAtor,
    String observacao,
    OffsetDateTime criadoEm
) {}
