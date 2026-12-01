package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.NotificacaoResponse;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.Notificacao;
import com.padaria.plataforma_padaria_back.model.enums.DestinatarioNotificacao;
import com.padaria.plataforma_padaria_back.repository.NotificacaoRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacaoService {
    private final NotificacaoRepository repository;

    public NotificacaoService(NotificacaoRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<NotificacaoResponse> listar(String tipoUsuario, Long usuarioId) {
        List<Notificacao> itens = switch (tipoUsuario) {
            case "CLIENTE" -> repository.findAllByClienteIdAndDestinatarioOrderByCriadaEmDesc(usuarioId, DestinatarioNotificacao.CLIENTE);
            case "FUNCIONARIO" -> repository.findAllByDestinatarioOrderByCriadaEmDesc(DestinatarioNotificacao.CAIXA);
            default -> throw new RegraNegocioException("Perfil não autorizado para consultar notificações.", HttpStatus.FORBIDDEN);
        };
        return itens.stream().map(this::map).toList();
    }

    @Transactional
    public NotificacaoResponse marcarComoLida(Long id, String tipoUsuario, Long usuarioId) {
        Notificacao n = repository.findById(id)
            .orElseThrow(() -> new RegraNegocioException("Notificação não encontrada.", HttpStatus.NOT_FOUND));
        validarDestinatario(n, tipoUsuario, usuarioId);
        if (n.getLidaEm() == null) n.setLidaEm(OffsetDateTime.now(ZoneOffset.UTC));
        return map(repository.save(n));
    }

    @Transactional
    public int marcarTodasComoLidas(String tipoUsuario, Long usuarioId) {
        List<Notificacao> itens = switch (tipoUsuario) {
            case "CLIENTE" -> repository.findAllByClienteIdAndDestinatarioOrderByCriadaEmDesc(usuarioId, DestinatarioNotificacao.CLIENTE);
            case "FUNCIONARIO" -> repository.findAllByDestinatarioOrderByCriadaEmDesc(DestinatarioNotificacao.CAIXA);
            default -> throw new RegraNegocioException("Perfil não autorizado para consultar notificações.", HttpStatus.FORBIDDEN);
        };
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        int alteradas = 0;
        for (Notificacao n : itens) {
            if (n.getLidaEm() == null) { n.setLidaEm(agora); alteradas++; }
        }
        repository.saveAll(itens);
        return alteradas;
    }

    private void validarDestinatario(Notificacao n, String tipoUsuario, Long usuarioId) {
        boolean permitido = "CLIENTE".equals(tipoUsuario)
            ? n.getDestinatario() == DestinatarioNotificacao.CLIENTE && n.getCliente() != null && n.getCliente().getId().equals(usuarioId)
            : "FUNCIONARIO".equals(tipoUsuario) && n.getDestinatario() == DestinatarioNotificacao.CAIXA;
        if (!permitido) throw new RegraNegocioException("Você não pode acessar essa notificação.", HttpStatus.FORBIDDEN);
    }

    private NotificacaoResponse map(Notificacao n) {
        return new NotificacaoResponse(n.getId(), n.getPedido() == null ? null : n.getPedido().getId(),
            n.getMensagem(), n.getCriadaEm(), n.getLidaEm(), n.getLidaEm() != null);
    }
}
