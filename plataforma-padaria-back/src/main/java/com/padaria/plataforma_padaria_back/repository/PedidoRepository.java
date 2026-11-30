package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Pedido;
import com.padaria.plataforma_padaria_back.model.enums.StatusPedido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findAllByClienteIdOrderByCriadoEmDesc(Long clienteId);
    List<Pedido> findAllByStatusOrderByCriadoEmAsc(StatusPedido status);
}
