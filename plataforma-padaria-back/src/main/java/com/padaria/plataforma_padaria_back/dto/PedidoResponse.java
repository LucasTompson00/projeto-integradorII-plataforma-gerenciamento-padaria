package com.padaria.plataforma_padaria_back.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record PedidoResponse(
    Long id, Long clienteId, String clienteNome, OffsetDateTime criadoEm,
    LocalDate dataRetirada, String turnoRetirada, String status,
    String observacao, BigDecimal valorTotal, String motivoCancelamento,
    List<ItemResponse> itens
) {
    public record ItemResponse(Long produtoId, String nomeProduto, java.math.BigDecimal quantidade,
                               java.math.BigDecimal precoUnitario, java.math.BigDecimal subtotal) {}
}
