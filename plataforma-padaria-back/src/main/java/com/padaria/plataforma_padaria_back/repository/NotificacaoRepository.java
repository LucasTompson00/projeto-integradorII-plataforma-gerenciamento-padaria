package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Notificacao;
import com.padaria.plataforma_padaria_back.model.enums.DestinatarioNotificacao;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findAllByClienteIdAndDestinatarioOrderByCriadaEmDesc(Long clienteId, DestinatarioNotificacao destinatario);
    List<Notificacao> findAllByDestinatarioOrderByCriadaEmDesc(DestinatarioNotificacao destinatario);
}
