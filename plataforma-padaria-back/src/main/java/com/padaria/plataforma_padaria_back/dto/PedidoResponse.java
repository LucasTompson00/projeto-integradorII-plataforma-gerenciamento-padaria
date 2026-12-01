package com.padaria.plataforma_padaria_back.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record PedidoResponse(
    Long id, Long clienteId, String clienteNome, OffsetDateTime criadoEm,
    LocalDate dataRetirada, String turnoRetirada, OffsetDateTime prazoLimiteRetirada, String status,
    String observacao, BigDecimal valorTotal, String motivoCancelamento,
    OffsetDateTime expiradoEm, String motivoExpiracao,
    List<ItemResponse> itens,
    List<HistoricoPedidoResponse> historico,
    List<SolicitacaoPedidoResponse> solicitacoes
) {
    public record ItemResponse(Long produtoId, String nomeProduto, BigDecimal quantidade,
                               BigDecimal precoUnitario, BigDecimal subtotal) {}
}
