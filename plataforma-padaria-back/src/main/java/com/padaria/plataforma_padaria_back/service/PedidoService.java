package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.*;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.*;
import com.padaria.plataforma_padaria_back.model.enums.*;
import com.padaria.plataforma_padaria_back.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;
    private final ProdutoRepository produtos;
    private final ConfigTurnoRepository turnos;
    private final ConfiguracaoRepository configuracoes;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final HistoricoStatusPedidoRepository historicos;
    private final NotificacaoRepository notificacoes;
    private final SolicitacaoPedidoRepository solicitacoes;

    public PedidoService(PedidoRepository pedidos, ClienteRepository clientes, FuncionarioRepository funcionarios,
        ProdutoRepository produtos, ConfigTurnoRepository turnos, ConfiguracaoRepository configuracoes,
        MovimentacaoEstoqueRepository movimentacoes, HistoricoStatusPedidoRepository historicos,
        NotificacaoRepository notificacoes, SolicitacaoPedidoRepository solicitacoes) {
        this.pedidos=pedidos; this.clientes=clientes; this.funcionarios=funcionarios; this.produtos=produtos;
        this.turnos=turnos; this.configuracoes=configuracoes; this.movimentacoes=movimentacoes;
        this.historicos=historicos; this.notificacoes=notificacoes; this.solicitacoes=solicitacoes;
    }

    @Transactional
    public PedidoResponse criar(Long clienteId, PedidoCreateRequest r) {
        Cliente cliente = clientes.findById(clienteId).orElseThrow(() -> new RegraNegocioException("Cliente não encontrado.", HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(cliente.getAtivo())) throw new RegraNegocioException("Conta desativada.", HttpStatus.FORBIDDEN);
        if (r.dataRetirada().isBefore(LocalDate.now(ZONE))) throw new RegraNegocioException("A data de retirada não pode estar no passado.", HttpStatus.BAD_REQUEST);

        ConfigTurno turno = turnos.buscarPorTurnoComBloqueio(r.turnoRetirada()).orElseThrow(() -> new RegraNegocioException("Turno de retirada não configurado.", HttpStatus.BAD_REQUEST));
        if (!Boolean.TRUE.equals(turno.getAtivo())) throw new RegraNegocioException("Esse turno não está disponível.", HttpStatus.CONFLICT);
        int antecedencia = configuracoes.findById((short) 1).map(Configuracao::getAntecedenciaMinimaMin).orElse(90);
        ZonedDateTime retiradaInicio = ZonedDateTime.of(r.dataRetirada(), turno.getHoraInicio(), ZONE);
        if (retiradaInicio.isBefore(ZonedDateTime.now(ZONE).plusMinutes(antecedencia))) throw new RegraNegocioException("Escolha uma data/turno com pelo menos " + antecedencia + " minutos de antecedência.", HttpStatus.BAD_REQUEST);
        long ocupacao = pedidos.countByDataRetiradaAndTurnoRetiradaAndStatusNotIn(r.dataRetirada(), r.turnoRetirada(), List.of(StatusPedido.CANCELADO, StatusPedido.EXPIRADO));
        if (ocupacao >= turno.getLimiteEncomendas()) throw new RegraNegocioException("O limite de pedidos desse turno foi atingido. Escolha outro horário.", HttpStatus.CONFLICT);

        Map<Long, BigDecimal> quantidades = new TreeMap<>();
        for (PedidoCreateRequest.ItemPedidoRequest item : r.itens()) {
            if (item.quantidade() == null || item.quantidade().signum() <= 0) throw new RegraNegocioException("As quantidades devem ser maiores que zero.", HttpStatus.BAD_REQUEST);
            quantidades.merge(item.produtoId(), item.quantidade(), BigDecimal::add);
        }
        if (quantidades.isEmpty()) throw new RegraNegocioException("Adicione ao menos um produto ao pedido.", HttpStatus.BAD_REQUEST);

        Pedido pedido = new Pedido(); pedido.setCliente(cliente); pedido.setDataRetirada(r.dataRetirada());
        pedido.setTurnoRetirada(r.turnoRetirada()); pedido.setObservacao(r.observacao()); pedido.setStatus(StatusPedido.PENDENTE);
        int toleranciaRetirada = configuracoes.findById((short) 1).map(Configuracao::getToleranciaRetiradaMin).orElse(30);
        pedido.setPrazoLimiteRetirada(ZonedDateTime.of(r.dataRetirada(), turno.getHoraFim(), ZONE)
            .plusMinutes(toleranciaRetirada).toOffsetDateTime());
        pedido.setValorTotal(BigDecimal.ZERO);
        pedido = pedidos.saveAndFlush(pedido);

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> linha : quantidades.entrySet()) {
            Produto produto = produtos.buscarPorIdComBloqueio(linha.getKey()).orElseThrow(() -> new RegraNegocioException("Um dos produtos não foi encontrado.", HttpStatus.NOT_FOUND));
            BigDecimal quantidade = linha.getValue().setScale(3, RoundingMode.HALF_UP);
            if (quantidade.signum() <= 0) {
                throw new RegraNegocioException("A quantidade informada é menor que a quantidade mínima permitida.", HttpStatus.BAD_REQUEST);
            }
            if (!Boolean.TRUE.equals(produto.getAtivo())) throw new RegraNegocioException("O produto " + produto.getNome() + " não está disponível.", HttpStatus.CONFLICT);
            BigDecimal antes = produto.getEstoqueAtual();
            if (antes.compareTo(quantidade) < 0) throw new RegraNegocioException("Estoque insuficiente para " + produto.getNome() + ". Disponível: " + antes.stripTrailingZeros().toPlainString(), HttpStatus.CONFLICT);
            BigDecimal preco = precoAtual(produto);
            BigDecimal subtotal = preco.multiply(quantidade).setScale(2, RoundingMode.HALF_UP);
            ItemPedido item = new ItemPedido(); item.setPedido(pedido); item.setProduto(produto); item.setNomeProduto(produto.getNome());
            item.setQuantidade(quantidade); item.setPrecoUnitario(preco); item.setSubtotal(subtotal); pedido.adicionarItem(item);
            BigDecimal depois = antes.subtract(quantidade);
            produto.setEstoqueAtual(depois); atualizarStatusProduto(produto); produtos.save(produto);
            MovimentacaoEstoque m = new MovimentacaoEstoque(); m.setProduto(produto); m.setPedido(pedido); m.setTipo(TipoMovimentacaoEstoque.RESERVA_PEDIDO);
            m.setQuantidade(quantidade); m.setSaldoAnterior(antes); m.setSaldoPosterior(depois); m.setObservacao("Reserva do pedido #" + pedido.getId()); movimentacoes.save(m);
            total = total.add(subtotal);
        }
        pedido.setValorTotal(total.setScale(2, RoundingMode.HALF_UP));
        pedidos.save(pedido);
        registrarHistorico(pedido, null, StatusPedido.PENDENTE, TipoAtor.CLIENTE, cliente, null, "Pedido criado pelo cliente.");
        notificarCliente(pedido, "Recebemos seu pedido #" + pedido.getId() + ". A padaria irá confirmar em breve.");
        Notificacao caixa = new Notificacao(); caixa.setPedido(pedido); caixa.setDestinatario(DestinatarioNotificacao.CAIXA); caixa.setMensagem("Novo pedido #" + pedido.getId() + " de " + cliente.getNome() + "."); notificacoes.save(caixa);
        return map(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarCliente(Long clienteId) {
        return pedidos.findAllByClienteIdOrderByCriadoEmDesc(clienteId).stream().map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarTodos() { return pedidos.findAllByOrderByCriadoEmDesc().stream().map(this::map).toList(); }

    @Transactional
    public PedidoResponse atualizarStatus(Long pedidoId, StatusPedido novoStatus, String observacao, Long funcionarioId) {
        Pedido pedido = pedidos.findById(pedidoId).orElseThrow(() -> new RegraNegocioException("Pedido não encontrado.", HttpStatus.NOT_FOUND));
        StatusPedido anterior = pedido.getStatus();
        validarTransicao(anterior, novoStatus);
        if (novoStatus == StatusPedido.CANCELADO) cancelarERestituir(pedido, observacao);
        else {
            pedido.setStatus(novoStatus);
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            if (novoStatus == StatusPedido.RECEBIDO) pedido.setRecebidoEm(agora);
            if (novoStatus == StatusPedido.CONCLUIDO) pedido.setConcluidoEm(agora);
            if (novoStatus == StatusPedido.RETIRADO) pedido.setRetiradoEm(agora);
        }
        pedidos.save(pedido);
        Funcionario funcionario = funcionarios.findById(funcionarioId).orElseThrow(() -> new RegraNegocioException("Funcionário não encontrado.", HttpStatus.UNAUTHORIZED));
        registrarHistorico(pedido, anterior, novoStatus, TipoAtor.FUNCIONARIO, null, funcionario, observacao);
        notificarCliente(pedido, "O status do pedido #" + pedido.getId() + " foi atualizado para " + novoStatus.name() + ".");
        return map(pedido);
    }

    @Transactional
    public SolicitacaoPedidoResponse criarSolicitacao(Long pedidoId, Long clienteId, SolicitacaoPedidoRequest r) {
        Pedido pedido = pedidos.findById(pedidoId).orElseThrow(() -> new RegraNegocioException("Pedido não encontrado.", HttpStatus.NOT_FOUND));
        if (!pedido.getCliente().getId().equals(clienteId)) throw new RegraNegocioException("Você não pode solicitar alterações em outro pedido.", HttpStatus.FORBIDDEN);
        if (pedido.getStatus() == StatusPedido.CANCELADO || pedido.getStatus() == StatusPedido.RETIRADO || pedido.getStatus() == StatusPedido.EXPIRADO) throw new RegraNegocioException("Esse pedido não aceita novas solicitações.", HttpStatus.CONFLICT);
        SolicitacaoPedido s = new SolicitacaoPedido(); s.setPedido(pedido); s.setTipo(r.tipo()); s.setMensagem(r.mensagem().trim());
        s = solicitacoes.save(s);
        Notificacao caixa = new Notificacao(); caixa.setPedido(pedido); caixa.setDestinatario(DestinatarioNotificacao.CAIXA); caixa.setMensagem("Nova solicitação " + r.tipo() + " para o pedido #" + pedidoId + "."); notificacoes.save(caixa);
        return map(s);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoPedidoResponse> listarSolicitacoes() { return solicitacoes.findAllByOrderByCriadaEmDesc().stream().map(this::map).toList(); }

    @Transactional
    public SolicitacaoPedidoResponse responderSolicitacao(Long id, RespostaSolicitacaoRequest r, Long funcionarioId) {
        SolicitacaoPedido s = solicitacoes.findById(id).orElseThrow(() -> new RegraNegocioException("Solicitação não encontrada.", HttpStatus.NOT_FOUND));
        if (s.getStatus() != StatusSolicitacaoPedido.PENDENTE) throw new RegraNegocioException("Essa solicitação já foi respondida.", HttpStatus.CONFLICT);
        Funcionario f = funcionarios.findById(funcionarioId).orElseThrow(() -> new RegraNegocioException("Funcionário não encontrado.", HttpStatus.UNAUTHORIZED));
        if (r.status() == StatusSolicitacaoPedido.PENDENTE) throw new RegraNegocioException("Escolha APROVADA ou RECUSADA.", HttpStatus.BAD_REQUEST);
        if (r.status() == StatusSolicitacaoPedido.APROVADA) {
            if (s.getTipo() == TipoSolicitacaoPedido.CANCELAMENTO) {
                validarTransicao(s.getPedido().getStatus(), StatusPedido.CANCELADO);
            } else if (s.getPedido().getStatus() == StatusPedido.CANCELADO
                || s.getPedido().getStatus() == StatusPedido.RETIRADO
                || s.getPedido().getStatus() == StatusPedido.EXPIRADO) {
                throw new RegraNegocioException("O pedido não aceita mais alterações.", HttpStatus.CONFLICT);
            }
        }
        s.setStatus(r.status()); s.setResposta(r.resposta()); s.setFuncionario(f); s.setRespondidaEm(OffsetDateTime.now(ZoneOffset.UTC));
        solicitacoes.save(s);
        if (r.status() == StatusSolicitacaoPedido.APROVADA && s.getTipo() == TipoSolicitacaoPedido.CANCELAMENTO) {
            StatusPedido anterior = s.getPedido().getStatus(); cancelarERestituir(s.getPedido(), "Cancelamento solicitado pelo cliente e aprovado pela padaria.");
            pedidos.save(s.getPedido()); registrarHistorico(s.getPedido(), anterior, StatusPedido.CANCELADO, TipoAtor.FUNCIONARIO, null, f, "Solicitação de cancelamento aprovada.");
        }
        String decisao = r.status() == StatusSolicitacaoPedido.APROVADA ? "aprovada" : "recusada";
        String complemento = s.getTipo() == TipoSolicitacaoPedido.ALTERACAO && r.status() == StatusSolicitacaoPedido.APROVADA
            ? " A equipe deverá combinar os detalhes da alteração com o cliente antes de preparar o pedido." : "";
        notificarCliente(s.getPedido(), "Sua solicitação do pedido #" + s.getPedido().getId() + " foi " + decisao + "." + complemento);
        return map(s);
    }

    private void validarTransicao(StatusPedido atual, StatusPedido novo) {
        boolean ok = (atual == StatusPedido.PENDENTE && (novo == StatusPedido.RECEBIDO || novo == StatusPedido.CANCELADO))
            || (atual == StatusPedido.RECEBIDO && (novo == StatusPedido.CONCLUIDO || novo == StatusPedido.CANCELADO))
            || (atual == StatusPedido.CONCLUIDO && novo == StatusPedido.RETIRADO);
        if (!ok) throw new RegraNegocioException("Transição de status não permitida: " + atual + " → " + novo + ".", HttpStatus.CONFLICT);
    }

    private void cancelarERestituir(Pedido pedido, String motivo) {
        if (pedido.getStatus() == StatusPedido.CANCELADO) return;
        for (ItemPedido item : pedido.getItens().stream().sorted(Comparator.comparing(i -> i.getProduto().getId())).toList()) {
            Produto p = produtos.buscarPorIdComBloqueio(item.getProduto().getId()).orElseThrow(() -> new RegraNegocioException("Produto do pedido não encontrado.", HttpStatus.NOT_FOUND));
            BigDecimal antes = p.getEstoqueAtual(); BigDecimal depois = antes.add(item.getQuantidade());
            p.setEstoqueAtual(depois); atualizarStatusProduto(p); produtos.save(p);
            MovimentacaoEstoque m = new MovimentacaoEstoque(); m.setProduto(p); m.setPedido(pedido); m.setTipo(TipoMovimentacaoEstoque.ESTORNO_CANCELAMENTO);
            m.setQuantidade(item.getQuantidade()); m.setSaldoAnterior(antes); m.setSaldoPosterior(depois); m.setObservacao("Estorno do pedido #" + pedido.getId()); movimentacoes.save(m);
        }
        pedido.setStatus(StatusPedido.CANCELADO); pedido.setCanceladoEm(OffsetDateTime.now(ZoneOffset.UTC)); pedido.setMotivoCancelamento(motivo);
    }

    private void registrarHistorico(Pedido p, StatusPedido anterior, StatusPedido novo, TipoAtor ator, Cliente c, Funcionario f, String obs) {
        HistoricoStatusPedido h = new HistoricoStatusPedido(); h.setPedido(p); h.setStatusAnterior(anterior); h.setStatusNovo(novo); h.setAtorTipo(ator); h.setCliente(c); h.setFuncionario(f); h.setObservacao(obs); historicos.save(h);
    }
    private void notificarCliente(Pedido p, String mensagem) { Notificacao n = new Notificacao(); n.setPedido(p); n.setDestinatario(DestinatarioNotificacao.CLIENTE); n.setCliente(p.getCliente()); n.setMensagem(mensagem); notificacoes.save(n); }
    private BigDecimal precoAtual(Produto p) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (p.getPrecoPromocional()!=null && p.getPromocaoInicio()!=null && p.getPromocaoFim()!=null && !now.isBefore(p.getPromocaoInicio()) && !now.isAfter(p.getPromocaoFim())) return p.getPrecoPromocional();
        return p.getPreco();
    }
    private void atualizarStatusProduto(Produto p) {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        if (p.getEstoqueAtual().signum() <= 0) p.setStatus(StatusProduto.ESGOTADO);
        else if (p.getPrecoPromocional()!=null && p.getPromocaoInicio()!=null && p.getPromocaoFim()!=null && !agora.isBefore(p.getPromocaoInicio()) && !agora.isAfter(p.getPromocaoFim())) p.setStatus(StatusProduto.EM_PROMOCAO);
        else if (p.getEstoqueMinimo()!=null && p.getEstoqueAtual().compareTo(p.getEstoqueMinimo()) <= 0) p.setStatus(StatusProduto.POUCAS_UNIDADES);
        else p.setStatus(StatusProduto.DISPONIVEL);
    }
    private PedidoResponse map(Pedido p) {
        List<PedidoResponse.ItemResponse> itens = p.getItens().stream()
            .map(i -> new PedidoResponse.ItemResponse(i.getProduto().getId(), i.getNomeProduto(), i.getQuantidade(), i.getPrecoUnitario(), i.getSubtotal()))
            .toList();
        List<HistoricoPedidoResponse> historico = historicos.findAllByPedidoIdOrderByCriadoEmAsc(p.getId()).stream()
            .map(h -> new HistoricoPedidoResponse(
                h.getStatusAnterior() == null ? null : h.getStatusAnterior().name(),
                h.getStatusNovo().name(), h.getAtorTipo().name(), h.getObservacao(), h.getCriadoEm()))
            .toList();
        List<SolicitacaoPedidoResponse> pedidosSolicitados = solicitacoes.findAllByPedidoIdOrderByCriadaEmDesc(p.getId()).stream()
            .map(this::map).toList();
        return new PedidoResponse(p.getId(), p.getCliente().getId(), p.getCliente().getNome(), p.getCriadoEm(),
            p.getDataRetirada(), p.getTurnoRetirada().name(), p.getStatus().name(), p.getObservacao(),
            p.getValorTotal(), p.getMotivoCancelamento(), itens, historico, pedidosSolicitados);
    }
    private SolicitacaoPedidoResponse map(SolicitacaoPedido s) { return new SolicitacaoPedidoResponse(s.getId(), s.getPedido().getId(), s.getPedido().getCliente().getId(), s.getPedido().getCliente().getNome(), s.getTipo().name(), s.getMensagem(), s.getStatus().name(), s.getResposta(), s.getCriadaEm()); }
}
