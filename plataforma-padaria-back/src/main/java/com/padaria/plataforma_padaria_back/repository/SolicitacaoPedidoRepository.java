package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.SolicitacaoPedido;
import com.padaria.plataforma_padaria_back.model.enums.StatusSolicitacaoPedido;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitacaoPedidoRepository extends JpaRepository<SolicitacaoPedido, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SolicitacaoPedido s where s.id = :id")
    Optional<SolicitacaoPedido> buscarPorIdComBloqueio(@Param("id") Long id);

    List<SolicitacaoPedido> findAllByPedidoIdOrderByCriadaEmDesc(Long pedidoId);
    List<SolicitacaoPedido> findAllByOrderByCriadaEmDesc();
    long countByStatus(StatusSolicitacaoPedido status);
    boolean existsByPedidoIdAndStatus(Long pedidoId, StatusSolicitacaoPedido status);
    List<SolicitacaoPedido> findAllByPedidoIdAndStatus(Long pedidoId, StatusSolicitacaoPedido status);
}
