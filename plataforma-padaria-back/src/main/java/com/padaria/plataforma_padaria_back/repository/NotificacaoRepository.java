package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findAllByClienteIdOrderByCriadaEmDesc(Long clienteId);
}
