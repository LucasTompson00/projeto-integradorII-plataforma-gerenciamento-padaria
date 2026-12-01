package com.padaria.plataforma_padaria_back.dto;

import com.padaria.plataforma_padaria_back.model.enums.TipoSolicitacaoPedido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record SolicitacaoPedidoRequest(
    @NotNull TipoSolicitacaoPedido tipo,
    @NotBlank @Size(max = 2000) String mensagem,
    @Size(max = 50) List<@Valid ItemAlteracaoRequest> itens
) {
    public record ItemAlteracaoRequest(
        @NotNull Long produtoId,
        @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantidade
    ) {}
}
