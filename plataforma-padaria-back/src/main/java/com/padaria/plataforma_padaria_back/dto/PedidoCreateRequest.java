package com.padaria.plataforma_padaria_back.dto;

import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record PedidoCreateRequest(
    @NotNull LocalDate dataRetirada,
    @NotNull TurnoEncomenda turnoRetirada,
    @Size(max = 1000) String observacao,
    @NotEmpty @Size(max = 50) List<@Valid ItemPedidoRequest> itens
) {
    public record ItemPedidoRequest(@NotNull Long produtoId, @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) java.math.BigDecimal quantidade) {}
}
