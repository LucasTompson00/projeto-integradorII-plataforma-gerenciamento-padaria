package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Pedido;
import com.padaria.plataforma_padaria_back.model.enums.StatusPedido;
import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findAllByClienteIdOrderByCriadoEmDesc(Long clienteId);
    List<Pedido> findAllByOrderByCriadoEmDesc();
    long countByDataRetiradaAndTurnoRetiradaAndStatusNotIn(LocalDate data, TurnoEncomenda turno, Collection<StatusPedido> status);
    long countByStatus(StatusPedido status);
}
