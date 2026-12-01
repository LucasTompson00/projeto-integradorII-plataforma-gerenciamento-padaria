package com.padaria.plataforma_padaria_back.dto;

import java.time.OffsetDateTime;

public record NotificacaoResponse(
    Long id, Long pedidoId, String mensagem, OffsetDateTime criadaEm,
    OffsetDateTime lidaEm, boolean lida
) {}
