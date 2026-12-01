package com.padaria.plataforma_padaria_back.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record SolicitacaoPedidoResponse(Long id, Long pedidoId, Long clienteId, String clienteNome,
    String tipo, String mensagem, String status, String resposta, OffsetDateTime criadaEm,
    List<ItemSolicitacaoResponse> itens) {
    public record ItemSolicitacaoResponse(Long produtoId, String nomeProduto, BigDecimal quantidade) {}
}
