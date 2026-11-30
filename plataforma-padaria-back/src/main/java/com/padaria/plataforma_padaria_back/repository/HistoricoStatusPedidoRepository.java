package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.HistoricoStatusPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HistoricoStatusPedidoRepository extends JpaRepository<HistoricoStatusPedido, Long> {
    List<HistoricoStatusPedido> findAllByPedidoIdOrderByCriadoEmAsc(Long pedidoId);
}
