package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Pedido;
import com.padaria.plataforma_padaria_back.model.enums.StatusPedido;
import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> buscarPorIdComBloqueio(@Param("id") Long id);

    List<Pedido> findAllByClienteIdOrderByCriadoEmDesc(Long clienteId);
    List<Pedido> findAllByOrderByCriadoEmDesc();
    long countByDataRetiradaAndTurnoRetiradaAndStatusNotIn(LocalDate data, TurnoEncomenda turno, Collection<StatusPedido> status);
    long countByStatus(StatusPedido status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.prazoLimiteRetirada is not null " +
        "and p.prazoLimiteRetirada <= :agora and p.status in :status order by p.id")
    List<Pedido> buscarPedidosVencidos(@Param("agora") OffsetDateTime agora,
        @Param("status") Collection<StatusPedido> status);
}
