package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProdutoRequest(
    @NotBlank @Size(max = 120) String nome,
    String descricao,
    Long categoriaId,
    @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal preco,
    @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal precoPromocional,
    OffsetDateTime promocaoInicio,
    OffsetDateTime promocaoFim,
    @DecimalMin("0.00") @Digits(integer = 9, fraction = 3) BigDecimal estoqueInicial,
    @DecimalMin("0.00") @Digits(integer = 9, fraction = 3) BigDecimal estoqueMinimo,
    @Size(max = 15) @Pattern(regexp = "UNIDADE|KG|G|L|ML") String unidadeMedida,
    String imagemUrl,
    Boolean ativo
) {}
