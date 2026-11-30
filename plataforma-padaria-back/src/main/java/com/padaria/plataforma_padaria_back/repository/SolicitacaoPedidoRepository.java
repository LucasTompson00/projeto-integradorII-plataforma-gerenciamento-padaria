package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.SolicitacaoPedido;
import com.padaria.plataforma_padaria_back.model.enums.StatusSolicitacaoPedido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitacaoPedidoRepository extends JpaRepository<SolicitacaoPedido, Long> {
    List<SolicitacaoPedido> findAllByPedidoIdOrderByCriadaEmDesc(Long pedidoId);
    List<SolicitacaoPedido> findAllByOrderByCriadaEmDesc();
    long countByStatus(StatusSolicitacaoPedido status);
}
