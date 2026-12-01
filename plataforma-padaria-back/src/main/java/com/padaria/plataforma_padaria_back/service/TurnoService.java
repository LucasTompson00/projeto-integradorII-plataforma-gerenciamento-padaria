package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.TurnoDisponibilidadeResponse;
import com.padaria.plataforma_padaria_back.dto.TurnoConfigRequest;
import com.padaria.plataforma_padaria_back.dto.TurnoConfigResponse;
import com.padaria.plataforma_padaria_back.model.ConfigTurno;
import com.padaria.plataforma_padaria_back.model.Configuracao;
import com.padaria.plataforma_padaria_back.model.enums.StatusPedido;
import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import com.padaria.plataforma_padaria_back.repository.ConfigTurnoRepository;
import com.padaria.plataforma_padaria_back.repository.ConfiguracaoRepository;
import com.padaria.plataforma_padaria_back.repository.PedidoRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;

@Service
public class TurnoService {
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final List<StatusPedido> STATUS_IGNORADOS = List.of(StatusPedido.CANCELADO, StatusPedido.EXPIRADO);

    private final ConfigTurnoRepository turnos;
    private final ConfiguracaoRepository configuracoes;
    private final PedidoRepository pedidos;

    public TurnoService(ConfigTurnoRepository turnos, ConfiguracaoRepository configuracoes, PedidoRepository pedidos) {
        this.turnos = turnos;
        this.configuracoes = configuracoes;
        this.pedidos = pedidos;
    }

    @Transactional(readOnly = true)
    public List<TurnoDisponibilidadeResponse> disponibilidade(LocalDate data) {
        if (data == null) {
            throw new RegraNegocioException("Informe a data de retirada.", HttpStatus.BAD_REQUEST);
        }
        if (data.isBefore(LocalDate.now(ZONE))) {
            throw new RegraNegocioException("A data de retirada não pode estar no passado.", HttpStatus.BAD_REQUEST);
        }

        int antecedenciaMinima = configuracoes.findById((short) 1)
            .map(Configuracao::getAntecedenciaMinimaMin).orElse(90);
        ZonedDateTime limiteMinimo = ZonedDateTime.now(ZONE).plusMinutes(antecedenciaMinima);

        return turnos.findAll().stream()
            .sorted(Comparator.comparing(ConfigTurno::getTurno))
            .map(turno -> montarDisponibilidade(data, turno, limiteMinimo))
            .toList();
    }


    @Transactional(readOnly = true)
    public List<TurnoConfigResponse> listarConfiguracoes() {
        return turnos.findAll().stream()
            .sorted(Comparator.comparing(ConfigTurno::getTurno))
            .map(this::mapConfiguracao)
            .toList();
    }

    @Transactional
    public TurnoConfigResponse atualizarConfiguracao(TurnoEncomenda codigo, TurnoConfigRequest request) {
        if (!request.horaInicio().isBefore(request.horaFim())) {
            throw new RegraNegocioException("O horário inicial precisa ser anterior ao horário final.", HttpStatus.BAD_REQUEST);
        }
        ConfigTurno turno = turnos.buscarPorTurnoComBloqueio(codigo)
            .orElseThrow(() -> new RegraNegocioException("Turno não encontrado.", HttpStatus.NOT_FOUND));
        turno.setHoraInicio(request.horaInicio());
        turno.setHoraFim(request.horaFim());
        turno.setLimiteEncomendas(request.limiteEncomendas());
        turno.setAtivo(request.ativo());
        return mapConfiguracao(turnos.save(turno));
    }

    private TurnoConfigResponse mapConfiguracao(ConfigTurno turno) {
        return new TurnoConfigResponse(turno.getTurno().name(), turno.getHoraInicio(), turno.getHoraFim(),
            turno.getLimiteEncomendas(), turno.getAtivo());
    }

    private TurnoDisponibilidadeResponse montarDisponibilidade(LocalDate data, ConfigTurno turno, ZonedDateTime limiteMinimo) {
        long reservados = pedidos.countByDataRetiradaAndTurnoRetiradaAndStatusNotIn(
            data, turno.getTurno(), STATUS_IGNORADOS);
        long vagas = Math.max(0L, turno.getLimiteEncomendas() - reservados);
        ZonedDateTime inicio = ZonedDateTime.of(data, turno.getHoraInicio(), ZONE);
        String motivo = null;
        boolean disponivel = true;

        if (!Boolean.TRUE.equals(turno.getAtivo())) {
            disponivel = false;
            motivo = "Turno desativado pela padaria.";
        } else if (inicio.isBefore(limiteMinimo)) {
            disponivel = false;
            motivo = "Não há antecedência suficiente para esse turno.";
        } else if (vagas == 0) {
            disponivel = false;
            motivo = "Limite de encomendas atingido para essa data.";
        }

        return new TurnoDisponibilidadeResponse(
            turno.getTurno().name(), turno.getHoraInicio(), turno.getHoraFim(),
            turno.getLimiteEncomendas(), reservados, vagas, disponivel, motivo);
    }
}
