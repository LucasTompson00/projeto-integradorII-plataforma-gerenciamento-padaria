package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.SolicitacaoPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SolicitacaoPedidoRepository extends JpaRepository<SolicitacaoPedido, Long> {
    List<SolicitacaoPedido> findAllByPedidoIdOrderByCriadaEmDesc(Long pedidoId);
}
