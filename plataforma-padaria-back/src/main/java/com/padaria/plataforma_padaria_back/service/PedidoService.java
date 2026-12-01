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
    private static final List<StatusPedido> STATUS_ATIVOS = List.of(
        StatusPedido.PENDENTE, StatusPedido.RECEBIDO, StatusPedido.CONCLUIDO);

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
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.funcionarios = funcionarios;
        this.produtos = produtos;
        this.turnos = turnos;
        this.configuracoes = configuracoes;
        this.movimentacoes = movimentacoes;
        this.historicos = historicos;
        this.notificacoes = notificacoes;
        this.solicitacoes = solicitacoes;
    }

    @Transactional
    public PedidoResponse criar(Long clienteId, PedidoCreateRequest r) {
        Cliente cliente = clientes.findById(clienteId)
            .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado.", HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(cliente.getAtivo())) {
            throw new RegraNegocioException("Conta desativada.", HttpStatus.FORBIDDEN);
        }
        if (r.dataRetirada().isBefore(LocalDate.now(ZONE))) {
            throw new RegraNegocioException("A data de retirada não pode estar no passado.", HttpStatus.BAD_REQUEST);
        }

        ConfigTurno turno = turnos.buscarPorTurnoComBloqueio(r.turnoRetirada())
            .orElseThrow(() -> new RegraNegocioException("Turno de retirada não configurado.", HttpStatus.BAD_REQUEST));
        if (!Boolean.TRUE.equals(turno.getAtivo())) {
            throw new RegraNegocioException("Esse turno não está disponível.", HttpStatus.CONFLICT);
        }
        int antecedencia = configuracoes.findById((short) 1)
            .map(Configuracao::getAntecedenciaMinimaMin).orElse(90);
        ZonedDateTime retiradaInicio = ZonedDateTime.of(r.dataRetirada(), turno.getHoraInicio(), ZONE);
        if (retiradaInicio.isBefore(ZonedDateTime.now(ZONE).plusMinutes(antecedencia))) {
            throw new RegraNegocioException("Escolha uma data/turno com pelo menos " + antecedencia + " minutos de antecedência.", HttpStatus.BAD_REQUEST);
        }
        long ocupacao = pedidos.countByDataRetiradaAndTurnoRetiradaAndStatusNotIn(
            r.dataRetirada(), r.turnoRetirada(), List.of(StatusPedido.CANCELADO, StatusPedido.EXPIRADO));
        if (ocupacao >= turno.getLimiteEncomendas()) {
            throw new RegraNegocioException("O limite de pedidos desse turno foi atingido. Escolha outro horário.", HttpStatus.CONFLICT);
        }

        Map<Long, BigDecimal> quantidades = agregarQuantidades(r.itens().stream()
            .map(item -> new LinhaQuantidade(item.produtoId(), item.quantidade())).toList());
        if (quantidades.isEmpty()) {
            throw new RegraNegocioException("Adicione ao menos um produto ao pedido.", HttpStatus.BAD_REQUEST);
        }

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setDataRetirada(r.dataRetirada());
        pedido.setTurnoRetirada(r.turnoRetirada());
        pedido.setObservacao(r.observacao());
        pedido.setStatus(StatusPedido.PENDENTE);
        int toleranciaRetirada = configuracoes.findById((short) 1)
            .map(Configuracao::getToleranciaRetiradaMin).orElse(30);
        pedido.setPrazoLimiteRetirada(ZonedDateTime.of(r.dataRetirada(), turno.getHoraFim(), ZONE)
            .plusMinutes(toleranciaRetirada).toOffsetDateTime());
        pedido.setValorTotal(BigDecimal.ZERO);
        pedido = pedidos.saveAndFlush(pedido);

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> linha : quantidades.entrySet()) {
            Produto produto = produtos.buscarPorIdComBloqueio(linha.getKey())
                .orElseThrow(() -> new RegraNegocioException("Um dos produtos não foi encontrado.", HttpStatus.NOT_FOUND));
            BigDecimal quantidade = normalizarQuantidade(linha.getValue());
            validarQuantidadePorUnidade(produto, quantidade);
            if (!Boolean.TRUE.equals(produto.getAtivo())) {
                throw new RegraNegocioException("O produto " + produto.getNome() + " não está disponível.", HttpStatus.CONFLICT);
            }
            BigDecimal antes = produto.getEstoqueAtual();
            if (antes.compareTo(quantidade) < 0) {
                throw new RegraNegocioException("Estoque insuficiente para " + produto.getNome() + ". Disponível: " + antes.stripTrailingZeros().toPlainString(), HttpStatus.CONFLICT);
            }
            BigDecimal preco = precoAtual(produto);
            BigDecimal subtotal = preco.multiply(quantidade).setScale(2, RoundingMode.HALF_UP);
            ItemPedido item = new ItemPedido();
            item.setPedido(pedido);
            item.setProduto(produto);
            item.setNomeProduto(produto.getNome());
            item.setQuantidade(quantidade);
            item.setPrecoUnitario(preco);
            item.setSubtotal(subtotal);
            pedido.adicionarItem(item);

            BigDecimal depois = antes.subtract(quantidade);
            produto.setEstoqueAtual(depois);
            atualizarStatusProduto(produto);
            produtos.save(produto);
            registrarMovimentacao(produto, pedido, null, TipoMovimentacaoEstoque.RESERVA_PEDIDO,
                quantidade, antes, depois, "Reserva do pedido #" + pedido.getId());
            total = total.add(subtotal);
        }
        pedido.setValorTotal(total.setScale(2, RoundingMode.HALF_UP));
        pedidos.save(pedido);
        registrarHistorico(pedido, null, StatusPedido.PENDENTE, TipoAtor.CLIENTE, cliente, null, "Pedido criado pelo cliente.");
        notificarCliente(pedido, "Recebemos seu pedido #" + pedido.getId() + ". A padaria irá confirmar em breve.");
        notificarCaixa(pedido, "Novo pedido #" + pedido.getId() + " de " + cliente.getNome() + ".");
        return map(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarCliente(Long clienteId) {
        return pedidos.findAllByClienteIdOrderByCriadoEmDesc(clienteId).stream().map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarTodos() {
        return pedidos.findAllByOrderByCriadoEmDesc().stream().map(this::map).toList();
    }

    @Transactional
    public PedidoResponse atualizarStatus(Long pedidoId, StatusPedido novoStatus, String observacao, Long funcionarioId) {
        Pedido pedido = pedidos.buscarPorIdComBloqueio(pedidoId)
            .orElseThrow(() -> new RegraNegocioException("Pedido não encontrado.", HttpStatus.NOT_FOUND));
        StatusPedido anterior = pedido.getStatus();
        validarTransicao(anterior, novoStatus);
        if (novoStatus == StatusPedido.CANCELADO) {
            cancelarERestituir(pedido, observacao);
        } else {
            pedido.setStatus(novoStatus);
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            if (novoStatus == StatusPedido.RECEBIDO) pedido.setRecebidoEm(agora);
            if (novoStatus == StatusPedido.CONCLUIDO) pedido.setConcluidoEm(agora);
            if (novoStatus == StatusPedido.RETIRADO) pedido.setRetiradoEm(agora);
        }
        if (novoStatus == StatusPedido.CONCLUIDO || novoStatus == StatusPedido.CANCELADO || novoStatus == StatusPedido.RETIRADO) {
            String motivoEncerramento = switch (novoStatus) {
                case CONCLUIDO -> "A padaria marcou o pedido como pronto antes de responder à solicitação.";
                case CANCELADO -> "A padaria cancelou o pedido antes de responder à solicitação.";
                case RETIRADO -> "O pedido foi retirado e não aceita mais solicitações pendentes.";
                default -> "A solicitação não pode mais ser aplicada a este pedido.";
            };
            encerrarSolicitacoesPendentes(pedido, motivoEncerramento);
        }
        pedidos.save(pedido);
        Funcionario funcionario = funcionarios.findById(funcionarioId)
            .orElseThrow(() -> new RegraNegocioException("Funcionário não encontrado.", HttpStatus.UNAUTHORIZED));
        registrarHistorico(pedido, anterior, novoStatus, TipoAtor.FUNCIONARIO, null, funcionario, observacao);
        notificarCliente(pedido, "O status do pedido #" + pedido.getId() + " foi atualizado para " + novoStatus.name() + ".");
        return map(pedido);
    }

    @Transactional
    public SolicitacaoPedidoResponse criarSolicitacao(Long pedidoId, Long clienteId, SolicitacaoPedidoRequest r) {
        Pedido pedido = pedidos.buscarPorIdComBloqueio(pedidoId)
            .orElseThrow(() -> new RegraNegocioException("Pedido não encontrado.", HttpStatus.NOT_FOUND));
        if (!pedido.getCliente().getId().equals(clienteId)) {
            throw new RegraNegocioException("Você não pode solicitar alterações em outro pedido.", HttpStatus.FORBIDDEN);
        }
        if (pedido.getStatus() != StatusPedido.PENDENTE && pedido.getStatus() != StatusPedido.RECEBIDO) {
            throw new RegraNegocioException("Esse pedido não aceita novas solicitações. Pedidos prontos ou finalizados devem ser tratados diretamente com a padaria.", HttpStatus.CONFLICT);
        }
        if (solicitacoes.existsByPedidoIdAndStatus(pedidoId, StatusSolicitacaoPedido.PENDENTE)) {
            throw new RegraNegocioException("Já existe uma solicitação aguardando resposta para esse pedido.", HttpStatus.CONFLICT);
        }

        SolicitacaoPedido s = new SolicitacaoPedido();
        s.setPedido(pedido);
        s.setTipo(r.tipo());
        s.setMensagem(r.mensagem().trim());
        if (r.tipo() == TipoSolicitacaoPedido.ALTERACAO) {
            if (r.itens() == null || r.itens().isEmpty()) {
                throw new RegraNegocioException("Informe a lista completa de produtos e quantidades desejadas.", HttpStatus.BAD_REQUEST);
            }
            Map<Long, BigDecimal> desejados = agregarQuantidades(r.itens().stream()
                .map(item -> new LinhaQuantidade(item.produtoId(), item.quantidade())).toList());
            if (desejados.isEmpty()) throw new RegraNegocioException("A alteração precisa conter ao menos um produto.", HttpStatus.BAD_REQUEST);
            for (Map.Entry<Long, BigDecimal> entry : desejados.entrySet()) {
                Produto produto = produtos.findById(entry.getKey())
                    .orElseThrow(() -> new RegraNegocioException("Um dos produtos solicitados não existe.", HttpStatus.NOT_FOUND));
                if (!Boolean.TRUE.equals(produto.getAtivo())) {
                    throw new RegraNegocioException("O produto " + produto.getNome() + " não está disponível para alteração.", HttpStatus.CONFLICT);
                }
                BigDecimal quantidade = normalizarQuantidade(entry.getValue());
                validarQuantidadePorUnidade(produto, quantidade);
                ItemSolicitacaoPedido item = new ItemSolicitacaoPedido();
                item.setProduto(produto);
                item.setNomeProduto(produto.getNome());
                item.setQuantidade(quantidade);
                s.adicionarItem(item);
            }
        } else if (r.itens() != null && !r.itens().isEmpty()) {
            throw new RegraNegocioException("Solicitações de cancelamento não devem enviar itens.", HttpStatus.BAD_REQUEST);
        }

        s = solicitacoes.saveAndFlush(s);
        notificarCaixa(pedido, "Nova solicitação de " + r.tipo().name().toLowerCase(Locale.ROOT) + " para o pedido #" + pedidoId + ".");
        return map(s);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoPedidoResponse> listarSolicitacoes() {
        return solicitacoes.findAllByOrderByCriadaEmDesc().stream().map(this::map).toList();
    }

    @Transactional
    public SolicitacaoPedidoResponse responderSolicitacao(Long id, RespostaSolicitacaoRequest r, Long funcionarioId) {
        SolicitacaoPedido referencia = solicitacoes.findById(id)
            .orElseThrow(() -> new RegraNegocioException("Solicitação não encontrada.", HttpStatus.NOT_FOUND));
        Pedido pedido = pedidos.buscarPorIdComBloqueio(referencia.getPedido().getId())
            .orElseThrow(() -> new RegraNegocioException("Pedido não encontrado.", HttpStatus.NOT_FOUND));
        SolicitacaoPedido s = solicitacoes.buscarPorIdComBloqueio(id)
            .orElseThrow(() -> new RegraNegocioException("Solicitação não encontrada.", HttpStatus.NOT_FOUND));
        if (s.getStatus() != StatusSolicitacaoPedido.PENDENTE) {
            throw new RegraNegocioException("Essa solicitação já foi respondida.", HttpStatus.CONFLICT);
        }
        Funcionario funcionario = funcionarios.findById(funcionarioId)
            .orElseThrow(() -> new RegraNegocioException("Funcionário não encontrado.", HttpStatus.UNAUTHORIZED));
        if (r.status() == StatusSolicitacaoPedido.PENDENTE) {
            throw new RegraNegocioException("Escolha APROVADA ou RECUSADA.", HttpStatus.BAD_REQUEST);
        }

        if (r.status() == StatusSolicitacaoPedido.APROVADA) {
            if (s.getTipo() == TipoSolicitacaoPedido.CANCELAMENTO) {
                StatusPedido anterior = pedido.getStatus();
                validarTransicao(anterior, StatusPedido.CANCELADO);
                cancelarERestituir(pedido, "Cancelamento solicitado pelo cliente e aprovado pela padaria.");
                pedidos.save(pedido);
                registrarHistorico(pedido, anterior, StatusPedido.CANCELADO, TipoAtor.FUNCIONARIO, null, funcionario, "Solicitação de cancelamento aprovada.");
            } else {
                if (pedido.getStatus() != StatusPedido.PENDENTE && pedido.getStatus() != StatusPedido.RECEBIDO) {
                    throw new RegraNegocioException("O pedido não aceita mais alterações de itens.", HttpStatus.CONFLICT);
                }
                aplicarAlteracaoAprovada(pedido, s);
                pedidos.save(pedido);
            }
        }

        s.setStatus(r.status());
        s.setResposta(r.resposta() == null || r.resposta().isBlank() ? null : r.resposta().trim());
        s.setFuncionario(funcionario);
        s.setRespondidaEm(OffsetDateTime.now(ZoneOffset.UTC));
        solicitacoes.save(s);
        String decisao = r.status() == StatusSolicitacaoPedido.APROVADA ? "aprovada" : "recusada";
        notificarCliente(pedido, "Sua solicitação do pedido #" + pedido.getId() + " foi " + decisao + ". "
            + (s.getTipo() == TipoSolicitacaoPedido.ALTERACAO && r.status() == StatusSolicitacaoPedido.APROVADA
                ? "Os itens e valores do pedido foram atualizados conforme solicitado." : ""));
        return map(s);
    }

    @Transactional
    public int expirarPedidosVencidos() {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        List<Pedido> vencidos = pedidos.buscarPedidosVencidos(agora, STATUS_ATIVOS);
        for (Pedido pedido : vencidos) {
            StatusPedido anterior = pedido.getStatus();
            String motivo = "Prazo de retirada encerrado em " + pedido.getPrazoLimiteRetirada() + ".";
            restituirEstoque(pedido, TipoMovimentacaoEstoque.ESTORNO_EXPIRACAO,
                "Estorno automático por expiração do pedido #" + pedido.getId());
            pedido.setStatus(StatusPedido.EXPIRADO);
            pedido.setExpiradoEm(agora);
            pedido.setMotivoExpiracao(motivo);
            pedidos.save(pedido);
            registrarHistorico(pedido, anterior, StatusPedido.EXPIRADO, TipoAtor.SISTEMA, null, null,
                "Pedido expirado automaticamente por não ter sido retirado dentro do prazo.");
            encerrarSolicitacoesPendentes(pedido, "Solicitação encerrada porque o pedido expirou.");
            notificarCliente(pedido, "O pedido #" + pedido.getId() + " expirou porque não foi retirado dentro do prazo. O estoque reservado foi liberado.");
            notificarCaixa(pedido, "O pedido #" + pedido.getId() + " expirou automaticamente; o estoque foi restituído.");
        }
        return vencidos.size();
    }

    private void encerrarSolicitacoesPendentes(Pedido pedido, String motivo) {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        for (SolicitacaoPedido solicitacao : solicitacoes.findAllByPedidoIdAndStatus(
            pedido.getId(), StatusSolicitacaoPedido.PENDENTE)) {
            solicitacao.setStatus(StatusSolicitacaoPedido.RECUSADA);
            solicitacao.setResposta(motivo);
            solicitacao.setRespondidaEm(agora);
        }
    }

    private void aplicarAlteracaoAprovada(Pedido pedido, SolicitacaoPedido solicitacao) {
        Map<Long, BigDecimal> atuais = new TreeMap<>();
        for (ItemPedido item : pedido.getItens()) {
            Long produtoId = item.getProduto().getId();
            atuais.merge(produtoId, item.getQuantidade(), BigDecimal::add);
        }
        Map<Long, BigDecimal> desejados = new TreeMap<>();
        for (ItemSolicitacaoPedido item : solicitacao.getItens()) {
            desejados.merge(item.getProduto().getId(), item.getQuantidade(), BigDecimal::add);
        }
        if (desejados.isEmpty()) {
            throw new RegraNegocioException("A solicitação não contém itens para aplicar.", HttpStatus.BAD_REQUEST);
        }

        TreeSet<Long> ids = new TreeSet<>();
        ids.addAll(atuais.keySet());
        ids.addAll(desejados.keySet());
        Map<Long, Produto> produtosBloqueados = new LinkedHashMap<>();
        for (Long id : ids) {
            Produto produto = produtos.buscarPorIdComBloqueio(id)
                .orElseThrow(() -> new RegraNegocioException("Um produto do pedido não foi encontrado.", HttpStatus.NOT_FOUND));
            produtosBloqueados.put(id, produto);
        }

        Map<Long, BigDecimal> saldosFinais = new LinkedHashMap<>();
        Map<Long, BigDecimal> precos = new LinkedHashMap<>();
        Map<Long, BigDecimal> subtotais = new LinkedHashMap<>();
        BigDecimal novoTotal = BigDecimal.ZERO;

        // Valida todos os produtos antes de gravar qualquer mudança de estoque.
        for (Long id : ids) {
            Produto produto = produtosBloqueados.get(id);
            BigDecimal quantidadeAtual = atuais.getOrDefault(id, BigDecimal.ZERO);
            BigDecimal quantidadeDesejada = desejados.getOrDefault(id, BigDecimal.ZERO);
            if (quantidadeDesejada.signum() > 0) {
                if (!Boolean.TRUE.equals(produto.getAtivo())) {
                    throw new RegraNegocioException("O produto " + produto.getNome() + " não está mais disponível.", HttpStatus.CONFLICT);
                }
                validarQuantidadePorUnidade(produto, quantidadeDesejada);
            }
            BigDecimal estoqueDisponivelComReservaDevolvida = produto.getEstoqueAtual().add(quantidadeAtual);
            if (estoqueDisponivelComReservaDevolvida.compareTo(quantidadeDesejada) < 0) {
                throw new RegraNegocioException("Estoque insuficiente para aplicar a alteração de " + produto.getNome()
                    + ". Disponível considerando a reserva atual: "
                    + estoqueDisponivelComReservaDevolvida.stripTrailingZeros().toPlainString(), HttpStatus.CONFLICT);
            }
            saldosFinais.put(id, estoqueDisponivelComReservaDevolvida.subtract(quantidadeDesejada));
            if (quantidadeDesejada.signum() > 0) {
                BigDecimal preco = precoAtual(produto);
                BigDecimal subtotal = preco.multiply(quantidadeDesejada).setScale(2, RoundingMode.HALF_UP);
                precos.put(id, preco);
                subtotais.put(id, subtotal);
                novoTotal = novoTotal.add(subtotal);
            }
        }

        // Aplica os saldos e registra a diferença líquida de cada produto.
        for (Long id : ids) {
            Produto produto = produtosBloqueados.get(id);
            BigDecimal antes = produto.getEstoqueAtual();
            BigDecimal depois = saldosFinais.get(id);
            BigDecimal diferenca = depois.subtract(antes);
            if (diferenca.compareTo(BigDecimal.ZERO) != 0) {
                produto.setEstoqueAtual(depois);
                atualizarStatusProduto(produto);
                produtos.save(produto);
                String direcao = diferenca.signum() > 0 ? "devolução ao estoque" : "reserva adicional";
                registrarMovimentacao(produto, pedido, null, TipoMovimentacaoEstoque.ALTERACAO_PEDIDO,
                    diferenca.abs(), antes, depois, "Alteração aprovada do pedido #" + pedido.getId() + ": " + direcao + ".");
            }
        }

        // Atualiza linhas existentes, remove as que saíram e cria as novas.
        Iterator<ItemPedido> iterator = pedido.getItens().iterator();
        while (iterator.hasNext()) {
            ItemPedido atual = iterator.next();
            if (!desejados.containsKey(atual.getProduto().getId())) iterator.remove();
        }
        Map<Long, ItemPedido> restantes = new HashMap<>();
        for (ItemPedido item : pedido.getItens()) restantes.put(item.getProduto().getId(), item);
        for (Map.Entry<Long, BigDecimal> entry : desejados.entrySet()) {
            Long id = entry.getKey();
            Produto produto = produtosBloqueados.get(id);
            BigDecimal quantidade = entry.getValue();
            ItemPedido item = restantes.get(id);
            if (item == null) {
                item = new ItemPedido();
                item.setPedido(pedido);
                item.setProduto(produto);
                pedido.adicionarItem(item);
            }
            item.setNomeProduto(produto.getNome());
            item.setQuantidade(quantidade);
            item.setPrecoUnitario(precos.get(id));
            item.setSubtotal(subtotais.get(id));
        }
        pedido.setValorTotal(novoTotal.setScale(2, RoundingMode.HALF_UP));
    }

    private void validarTransicao(StatusPedido atual, StatusPedido novo) {
        boolean ok = (atual == StatusPedido.PENDENTE && (novo == StatusPedido.RECEBIDO || novo == StatusPedido.CANCELADO))
            || (atual == StatusPedido.RECEBIDO && (novo == StatusPedido.CONCLUIDO || novo == StatusPedido.CANCELADO))
            || (atual == StatusPedido.CONCLUIDO && novo == StatusPedido.RETIRADO);
        if (!ok) throw new RegraNegocioException("Transição de status não permitida: " + atual + " → " + novo + ".", HttpStatus.CONFLICT);
    }

    private void cancelarERestituir(Pedido pedido, String motivo) {
        if (pedido.getStatus() == StatusPedido.CANCELADO || pedido.getStatus() == StatusPedido.EXPIRADO) return;
        restituirEstoque(pedido, TipoMovimentacaoEstoque.ESTORNO_CANCELAMENTO,
            "Estorno do pedido #" + pedido.getId() + " por cancelamento.");
        pedido.setStatus(StatusPedido.CANCELADO);
        pedido.setCanceladoEm(OffsetDateTime.now(ZoneOffset.UTC));
        pedido.setMotivoCancelamento(motivo);
    }

    private void restituirEstoque(Pedido pedido, TipoMovimentacaoEstoque tipo, String observacao) {
        for (ItemPedido item : pedido.getItens().stream()
            .sorted(Comparator.comparing(i -> i.getProduto().getId())).toList()) {
            Produto produto = produtos.buscarPorIdComBloqueio(item.getProduto().getId())
                .orElseThrow(() -> new RegraNegocioException("Produto do pedido não encontrado.", HttpStatus.NOT_FOUND));
            BigDecimal antes = produto.getEstoqueAtual();
            BigDecimal depois = antes.add(item.getQuantidade());
            produto.setEstoqueAtual(depois);
            atualizarStatusProduto(produto);
            produtos.save(produto);
            registrarMovimentacao(produto, pedido, null, tipo, item.getQuantidade(), antes, depois, observacao);
        }
    }

    private Map<Long, BigDecimal> agregarQuantidades(List<LinhaQuantidade> linhas) {
        Map<Long, BigDecimal> resultado = new TreeMap<>();
        for (LinhaQuantidade linha : linhas) {
            if (linha.produtoId() == null || linha.quantidade() == null || linha.quantidade().signum() <= 0) {
                throw new RegraNegocioException("Informe produtos e quantidades maiores que zero.", HttpStatus.BAD_REQUEST);
            }
            resultado.merge(linha.produtoId(), linha.quantidade(), BigDecimal::add);
        }
        return resultado;
    }

    private BigDecimal normalizarQuantidade(BigDecimal quantidade) {
        BigDecimal normalizada = quantidade.setScale(3, RoundingMode.HALF_UP);
        if (normalizada.signum() <= 0) {
            throw new RegraNegocioException("A quantidade informada é menor que a quantidade mínima permitida.", HttpStatus.BAD_REQUEST);
        }
        return normalizada;
    }

    private void validarQuantidadePorUnidade(Produto produto, BigDecimal quantidade) {
        if ("UNIDADE".equalsIgnoreCase(produto.getUnidadeMedida())
            && quantidade.stripTrailingZeros().scale() > 0) {
            throw new RegraNegocioException("O produto " + produto.getNome() + " é vendido por unidade; informe uma quantidade inteira.", HttpStatus.BAD_REQUEST);
        }
    }

    private void registrarMovimentacao(Produto produto, Pedido pedido, Funcionario funcionario,
        TipoMovimentacaoEstoque tipo, BigDecimal quantidade, BigDecimal antes, BigDecimal depois, String observacao) {
        MovimentacaoEstoque m = new MovimentacaoEstoque();
        m.setProduto(produto);
        m.setPedido(pedido);
        m.setFuncionario(funcionario);
        m.setTipo(tipo);
        m.setQuantidade(quantidade);
        m.setSaldoAnterior(antes);
        m.setSaldoPosterior(depois);
        m.setObservacao(observacao);
        movimentacoes.save(m);
    }

    private void registrarHistorico(Pedido p, StatusPedido anterior, StatusPedido novo,
        TipoAtor ator, Cliente cliente, Funcionario funcionario, String observacao) {
        HistoricoStatusPedido h = new HistoricoStatusPedido();
        h.setPedido(p);
        h.setStatusAnterior(anterior);
        h.setStatusNovo(novo);
        h.setAtorTipo(ator);
        h.setCliente(cliente);
        h.setFuncionario(funcionario);
        h.setObservacao(observacao);
        historicos.save(h);
    }

    private void notificarCliente(Pedido p, String mensagem) {
        Notificacao n = new Notificacao();
        n.setPedido(p);
        n.setDestinatario(DestinatarioNotificacao.CLIENTE);
        n.setCliente(p.getCliente());
        n.setMensagem(mensagem);
        notificacoes.save(n);
    }

    private void notificarCaixa(Pedido p, String mensagem) {
        Notificacao n = new Notificacao();
        n.setPedido(p);
        n.setDestinatario(DestinatarioNotificacao.CAIXA);
        n.setMensagem(mensagem);
        notificacoes.save(n);
    }

    private BigDecimal precoAtual(Produto p) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (p.getPrecoPromocional() != null && p.getPromocaoInicio() != null && p.getPromocaoFim() != null
            && !now.isBefore(p.getPromocaoInicio()) && !now.isAfter(p.getPromocaoFim())) {
            return p.getPrecoPromocional();
        }
        return p.getPreco();
    }

    private void atualizarStatusProduto(Produto p) {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        if (p.getEstoqueAtual().signum() <= 0) p.setStatus(StatusProduto.ESGOTADO);
        else if (p.getPrecoPromocional() != null && p.getPromocaoInicio() != null && p.getPromocaoFim() != null
            && !agora.isBefore(p.getPromocaoInicio()) && !agora.isAfter(p.getPromocaoFim())) p.setStatus(StatusProduto.EM_PROMOCAO);
        else if (p.getEstoqueMinimo() != null && p.getEstoqueAtual().compareTo(p.getEstoqueMinimo()) <= 0) p.setStatus(StatusProduto.POUCAS_UNIDADES);
        else p.setStatus(StatusProduto.DISPONIVEL);
    }

    private PedidoResponse map(Pedido p) {
        List<PedidoResponse.ItemResponse> itens = p.getItens().stream()
            .map(i -> new PedidoResponse.ItemResponse(i.getProduto().getId(), i.getNomeProduto(),
                i.getQuantidade(), i.getPrecoUnitario(), i.getSubtotal())).toList();
        List<HistoricoPedidoResponse> historico = historicos.findAllByPedidoIdOrderByCriadoEmAsc(p.getId()).stream()
            .map(h -> new HistoricoPedidoResponse(h.getStatusAnterior() == null ? null : h.getStatusAnterior().name(),
                h.getStatusNovo().name(), h.getAtorTipo().name(), h.getObservacao(), h.getCriadoEm())).toList();
        List<SolicitacaoPedidoResponse> pedidosSolicitados = solicitacoes.findAllByPedidoIdOrderByCriadaEmDesc(p.getId())
            .stream().map(this::map).toList();
        return new PedidoResponse(p.getId(), p.getCliente().getId(), p.getCliente().getNome(), p.getCriadoEm(),
            p.getDataRetirada(), p.getTurnoRetirada().name(), p.getPrazoLimiteRetirada(), p.getStatus().name(), p.getObservacao(),
            p.getValorTotal(), p.getMotivoCancelamento(), p.getExpiradoEm(), p.getMotivoExpiracao(),
            itens, historico, pedidosSolicitados);
    }

    private SolicitacaoPedidoResponse map(SolicitacaoPedido s) {
        List<SolicitacaoPedidoResponse.ItemSolicitacaoResponse> itens = s.getItens().stream()
            .map(i -> new SolicitacaoPedidoResponse.ItemSolicitacaoResponse(
                i.getProduto().getId(), i.getNomeProduto(), i.getQuantidade())).toList();
        return new SolicitacaoPedidoResponse(s.getId(), s.getPedido().getId(), s.getPedido().getCliente().getId(),
            s.getPedido().getCliente().getNome(), s.getTipo().name(), s.getMensagem(), s.getStatus().name(),
            s.getResposta(), s.getCriadaEm(), itens);
    }

    private record LinhaQuantidade(Long produtoId, BigDecimal quantidade) {}
}
