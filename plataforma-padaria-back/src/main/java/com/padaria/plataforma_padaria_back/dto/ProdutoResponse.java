package com.padaria.plataforma_padaria_back.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProdutoResponse(
    Long id, String nome, String descricao, Long categoriaId, String categoria,
    BigDecimal preco, BigDecimal precoPromocional, BigDecimal precoAtual,
    OffsetDateTime promocaoInicio, OffsetDateTime promocaoFim,
    BigDecimal estoqueAtual, BigDecimal estoqueMinimo, String unidadeMedida,
    String imagemUrl, String status, Boolean ativo
) {}
