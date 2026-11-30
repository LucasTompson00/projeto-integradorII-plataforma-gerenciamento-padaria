package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.*;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.*;
import com.padaria.plataforma_padaria_back.model.enums.StatusProduto;
import com.padaria.plataforma_padaria_back.model.enums.TipoMovimentacaoEstoque;
import com.padaria.plataforma_padaria_back.repository.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdutoService {
    private final ProdutoRepository produtos;
    private final CategoriaProdutoRepository categorias;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final FuncionarioRepository funcionarios;

    public ProdutoService(ProdutoRepository produtos, CategoriaProdutoRepository categorias,
        MovimentacaoEstoqueRepository movimentacoes, FuncionarioRepository funcionarios) {
        this.produtos=produtos; this.categorias=categorias; this.movimentacoes=movimentacoes; this.funcionarios=funcionarios;
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listarPublicos() { return produtos.findAllByAtivoTrueOrderByNomeAsc().stream().map(this::toResponse).toList(); }
    @Transactional(readOnly = true)
    public List<ProdutoResponse> listarTodos() { return produtos.findAllByOrderByNomeAsc().stream().map(this::toResponse).toList(); }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest r, Long funcionarioId) {
        Produto p = new Produto(); preencher(p, r, true);
        Produto salvo = produtos.save(p);
        if (p.getEstoqueAtual().compareTo(BigDecimal.ZERO) > 0) registrarMovimentacao(salvo, funcionarioId, TipoMovimentacaoEstoque.ENTRADA, p.getEstoqueAtual(), BigDecimal.ZERO, p.getEstoqueAtual(), "Estoque inicial do produto");
        return toResponse(salvo);
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest r) {
        Produto p = produtos.findById(id).orElseThrow(() -> new RegraNegocioException("Produto não encontrado.", HttpStatus.NOT_FOUND));
        preencher(p, r, false);
        return toResponse(produtos.save(p));
    }

    @Transactional
    public void desativar(Long id) {
        Produto p = produtos.findById(id).orElseThrow(() -> new RegraNegocioException("Produto não encontrado.", HttpStatus.NOT_FOUND));
        p.setAtivo(false); produtos.save(p);
    }

    @Transactional
    public ProdutoResponse movimentar(Long id, MovimentacaoEstoqueRequest r, Long funcionarioId) {
        Produto p = produtos.buscarPorIdComBloqueio(id).orElseThrow(() -> new RegraNegocioException("Produto não encontrado.", HttpStatus.NOT_FOUND));
        if (r.quantidade() == null || r.quantidade().signum() < 0 || (r.tipo() != TipoMovimentacaoEstoque.AJUSTE && r.quantidade().signum() <= 0)) throw new RegraNegocioException("Informe uma quantidade válida para a movimentação.", HttpStatus.BAD_REQUEST);
        BigDecimal antes = p.getEstoqueAtual();
        BigDecimal depois;
        TipoMovimentacaoEstoque tipo = r.tipo();
        switch (tipo) {
            case ENTRADA -> depois = antes.add(r.quantidade());
            case SAIDA -> { depois = antes.subtract(r.quantidade()); if (depois.signum() < 0) throw new RegraNegocioException("Estoque insuficiente para essa saída.", HttpStatus.CONFLICT); }
            case AJUSTE -> depois = r.quantidade();
            default -> throw new RegraNegocioException("Tipo de movimentação inválido para ajuste manual.", HttpStatus.BAD_REQUEST);
        }
        BigDecimal quantidadeMovimentada = tipo == TipoMovimentacaoEstoque.AJUSTE ? antes.subtract(depois).abs() : r.quantidade();
        if (quantidadeMovimentada.signum() == 0) throw new RegraNegocioException("O estoque já possui essa quantidade.", HttpStatus.BAD_REQUEST);
        p.setEstoqueAtual(depois); atualizarStatus(p); produtos.save(p);
        registrarMovimentacao(p, funcionarioId, tipo, quantidadeMovimentada, antes, depois, r.observacao());
        return toResponse(p);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoqueResponse> listarMovimentacoes() {
        return movimentacoes.findTop100ByOrderByCriadaEmDesc().stream().map(m -> new MovimentacaoEstoqueResponse(
            m.getId(), m.getProduto().getId(), m.getProduto().getNome(), m.getTipo().name(), m.getQuantidade(),
            m.getSaldoAnterior(), m.getSaldoPosterior(), m.getObservacao(), m.getCriadaEm())).toList();
    }

    private void preencher(Produto p, ProdutoRequest r, boolean novo) {
        p.setNome(r.nome().trim()); p.setDescricao(r.descricao()); p.setPreco(r.preco());
        p.setPrecoPromocional(r.precoPromocional()); p.setPromocaoInicio(r.promocaoInicio()); p.setPromocaoFim(r.promocaoFim());
        if (r.categoriaId() != null) p.setCategoria(categorias.findById(r.categoriaId()).orElseThrow(() -> new RegraNegocioException("Categoria não encontrada.", HttpStatus.BAD_REQUEST)));
        else p.setCategoria(null);
        if (novo) p.setEstoqueAtual(r.estoqueInicial() == null ? BigDecimal.ZERO : r.estoqueInicial());
        if (r.estoqueMinimo() != null) p.setEstoqueMinimo(r.estoqueMinimo());
        if (r.unidadeMedida() != null && !r.unidadeMedida().isBlank()) p.setUnidadeMedida(r.unidadeMedida().trim().toUpperCase());
        if (r.imagemUrl() != null) p.setImagemUrl(r.imagemUrl().trim());
        if (r.ativo() != null) p.setAtivo(r.ativo());
        if (p.getPrecoPromocional() != null && (p.getPromocaoInicio() == null || p.getPromocaoFim() == null)) throw new RegraNegocioException("Informe início e fim da promoção.", HttpStatus.BAD_REQUEST);
        if (p.getPrecoPromocional() != null && p.getPrecoPromocional().compareTo(p.getPreco()) >= 0) throw new RegraNegocioException("O preço promocional precisa ser menor que o preço normal.", HttpStatus.BAD_REQUEST);
        atualizarStatus(p);
    }

    private void atualizarStatus(Produto p) {
        if (p.getEstoqueAtual() == null || p.getEstoqueAtual().signum() <= 0) p.setStatus(StatusProduto.ESGOTADO);
        else if (p.getPrecoPromocional() != null && p.getPromocaoInicio() != null && p.getPromocaoFim() != null && !OffsetDateTime.now().isBefore(p.getPromocaoInicio()) && !OffsetDateTime.now().isAfter(p.getPromocaoFim())) p.setStatus(StatusProduto.EM_PROMOCAO);
        else if (p.getEstoqueMinimo() != null && p.getEstoqueAtual().compareTo(p.getEstoqueMinimo()) <= 0) p.setStatus(StatusProduto.POUCAS_UNIDADES);
        else p.setStatus(StatusProduto.DISPONIVEL);
    }

    private BigDecimal precoAtual(Produto p) {
        OffsetDateTime agora = OffsetDateTime.now();
        if (p.getPrecoPromocional() != null && p.getPromocaoInicio() != null && p.getPromocaoFim() != null && !agora.isBefore(p.getPromocaoInicio()) && !agora.isAfter(p.getPromocaoFim())) return p.getPrecoPromocional();
        return p.getPreco();
    }

    private ProdutoResponse toResponse(Produto p) {
        return new ProdutoResponse(p.getId(), p.getNome(), p.getDescricao(), p.getCategoria() == null ? null : p.getCategoria().getId(),
            p.getCategoria() == null ? null : p.getCategoria().getNome(), p.getPreco(), p.getPrecoPromocional(), precoAtual(p),
            p.getPromocaoInicio(), p.getPromocaoFim(), p.getEstoqueAtual(), p.getEstoqueMinimo(), p.getUnidadeMedida(),
            p.getImagemUrl(), p.getStatus().name(), p.getAtivo());
    }

    private void registrarMovimentacao(Produto p, Long funcionarioId, TipoMovimentacaoEstoque tipo, BigDecimal quantidade, BigDecimal antes, BigDecimal depois, String observacao) {
        MovimentacaoEstoque m = new MovimentacaoEstoque(); m.setProduto(p); m.setTipo(tipo); m.setQuantidade(quantidade);
        m.setSaldoAnterior(antes); m.setSaldoPosterior(depois); m.setObservacao(observacao);
        if (funcionarioId != null) funcionarios.findById(funcionarioId).ifPresent(m::setFuncionario);
        movimentacoes.save(m);
    }
}
