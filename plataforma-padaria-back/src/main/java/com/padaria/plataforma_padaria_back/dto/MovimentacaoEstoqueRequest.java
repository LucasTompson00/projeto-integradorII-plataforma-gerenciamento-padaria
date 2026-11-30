package com.padaria.plataforma_padaria_back.dto;

import com.padaria.plataforma_padaria_back.model.enums.TipoMovimentacaoEstoque;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public record MovimentacaoEstoqueRequest(
    @NotNull TipoMovimentacaoEstoque tipo,
    @NotNull @DecimalMin("0.000") @Digits(integer = 9, fraction = 3) BigDecimal quantidade,
    String observacao
) {}
