package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.ItemPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {
    List<ItemPedido> findAllByPedidoId(Long pedidoId);
}
