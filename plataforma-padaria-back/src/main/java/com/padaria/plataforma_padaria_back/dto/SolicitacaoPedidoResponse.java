package com.padaria.plataforma_padaria_back.dto;

import java.time.OffsetDateTime;

public record SolicitacaoPedidoResponse(Long id, Long pedidoId, Long clienteId, String clienteNome,
    String tipo, String mensagem, String status, String resposta, OffsetDateTime criadaEm) {}
