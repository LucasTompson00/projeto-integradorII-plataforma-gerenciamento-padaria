package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.MovimentacaoEstoqueRequest;
import com.padaria.plataforma_padaria_back.dto.MovimentacaoEstoqueResponse;
import com.padaria.plataforma_padaria_back.dto.ProdutoRequest;
import com.padaria.plataforma_padaria_back.dto.ProdutoResponse;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.CategoriaProduto;
import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.model.MovimentacaoEstoque;
import com.padaria.plataforma_padaria_back.model.Produto;
import com.padaria.plataforma_padaria_back.model.enums.StatusProduto;
import com.padaria.plataforma_padaria_back.model.enums.TipoMovimentacaoEstoque;
import com.padaria.plataforma_padaria_back.repository.CategoriaProdutoRepository;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import com.padaria.plataforma_padaria_back.repository.MovimentacaoEstoqueRepository;
import com.padaria.plataforma_padaria_back.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.net.URI;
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
        this.produtos = produtos;
        this.categorias = categorias;
        this.movimentacoes = movimentacoes;
        this.funcionarios = funcionarios;
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listarPublicos() {
        return produtos.findAllByAtivoTrueOrderByNomeAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listarTodos() {
        return produtos.findAllByOrderByNomeAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest request, Long funcionarioId) {
        Produto produto = new Produto();
        preencher(produto, request, true);
        Produto salvo = produtos.save(produto);
        if (salvo.getEstoqueAtual().compareTo(BigDecimal.ZERO) > 0) {
            registrarMovimentacao(salvo, funcionarioId, TipoMovimentacaoEstoque.ENTRADA,
                salvo.getEstoqueAtual(), BigDecimal.ZERO, salvo.getEstoqueAtual(), "Estoque inicial do produto");
        }
        return toResponse(salvo);
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest request) {
        Produto produto = produtos.findById(id).orElseThrow(() ->
            new RegraNegocioException("Produto não encontrado.", HttpStatus.NOT_FOUND));
        preencher(produto, request, false);
        return toResponse(produtos.save(produto));
    }

    @Transactional
    public void desativar(Long id) {
        Produto produto = produtos.findById(id).orElseThrow(() ->
            new RegraNegocioException("Produto não encontrado.", HttpStatus.NOT_FOUND));
        produto.setAtivo(false);
        produtos.save(produto);
    }

    @Transactional
    public ProdutoResponse movimentar(Long id, MovimentacaoEstoqueRequest request, Long funcionarioId) {
        Produto produto = produtos.buscarPorIdComBloqueio(id).orElseThrow(() ->
            new RegraNegocioException("Produto não encontrado.", HttpStatus.NOT_FOUND));

        if (request.quantidade() == null || request.quantidade().signum() < 0
            || (request.tipo() != TipoMovimentacaoEstoque.AJUSTE && request.quantidade().signum() <= 0)) {
            throw new RegraNegocioException("Informe uma quantidade válida para a movimentação.", HttpStatus.BAD_REQUEST);
        }

        BigDecimal saldoAnterior = produto.getEstoqueAtual();
        BigDecimal saldoPosterior;
        switch (request.tipo()) {
            case ENTRADA -> saldoPosterior = saldoAnterior.add(request.quantidade());
            case SAIDA -> {
                saldoPosterior = saldoAnterior.subtract(request.quantidade());
                if (saldoPosterior.signum() < 0) {
                    throw new RegraNegocioException("Estoque insuficiente para essa saída.", HttpStatus.CONFLICT);
                }
            }
            case AJUSTE -> saldoPosterior = request.quantidade();
            default -> throw new RegraNegocioException("Tipo de movimentação inválido para ajuste manual.", HttpStatus.BAD_REQUEST);
        }

        BigDecimal quantidadeMovimentada = request.tipo() == TipoMovimentacaoEstoque.AJUSTE
            ? saldoAnterior.subtract(saldoPosterior).abs() : request.quantidade();
        if (quantidadeMovimentada.signum() == 0) {
            throw new RegraNegocioException("O estoque já possui essa quantidade.", HttpStatus.BAD_REQUEST);
        }

        produto.setEstoqueAtual(saldoPosterior);
        atualizarStatusPersistido(produto);
        produtos.save(produto);
        registrarMovimentacao(produto, funcionarioId, request.tipo(), quantidadeMovimentada,
            saldoAnterior, saldoPosterior, request.observacao());
        return toResponse(produto);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoqueResponse> listarMovimentacoes() {
        return movimentacoes.findTop100ByOrderByCriadaEmDesc().stream().map(m -> new MovimentacaoEstoqueResponse(
            m.getId(), m.getProduto().getId(), m.getProduto().getNome(), m.getTipo().name(), m.getQuantidade(),
            m.getSaldoAnterior(), m.getSaldoPosterior(), m.getObservacao(), m.getCriadaEm())).toList();
    }

    private void preencher(Produto produto, ProdutoRequest request, boolean novo) {
        produto.setNome(request.nome().trim());
        produto.setDescricao(request.descricao() == null || request.descricao().isBlank() ? null : request.descricao().trim());
        produto.setPreco(request.preco());

        if (request.categoriaId() == null) {
            produto.setCategoria(null);
        } else {
            CategoriaProduto categoria = categorias.findById(request.categoriaId()).orElseThrow(() ->
                new RegraNegocioException("Categoria não encontrada.", HttpStatus.BAD_REQUEST));
            if (!Boolean.TRUE.equals(categoria.getAtivo())) {
                throw new RegraNegocioException("Selecione uma categoria ativa.", HttpStatus.BAD_REQUEST);
            }
            produto.setCategoria(categoria);
        }

        validarPromocao(request);
        produto.setPrecoPromocional(request.precoPromocional());
        produto.setPromocaoInicio(request.promocaoInicio());
        produto.setPromocaoFim(request.promocaoFim());

        if (novo) {
            produto.setEstoqueAtual(request.estoqueInicial() == null ? BigDecimal.ZERO : request.estoqueInicial());
        }
        if (request.estoqueMinimo() != null) produto.setEstoqueMinimo(request.estoqueMinimo());
        if (request.unidadeMedida() != null && !request.unidadeMedida().isBlank()) {
            produto.setUnidadeMedida(request.unidadeMedida().trim().toUpperCase());
        }
        produto.setImagemUrl(normalizarImagemUrl(request.imagemUrl()));
        if (request.ativo() != null) produto.setAtivo(request.ativo());
        atualizarStatusPersistido(produto);
    }

    private void validarPromocao(ProdutoRequest request) {
        boolean possuiPrecoPromocional = request.precoPromocional() != null;
        boolean possuiInicio = request.promocaoInicio() != null;
        boolean possuiFim = request.promocaoFim() != null;

        if (possuiPrecoPromocional && (!possuiInicio || !possuiFim)) {
            throw new RegraNegocioException("Informe a data inicial e final da promoção.", HttpStatus.BAD_REQUEST);
        }
        if (!possuiPrecoPromocional && (possuiInicio || possuiFim)) {
            throw new RegraNegocioException("Remova as datas ou informe um preço promocional.", HttpStatus.BAD_REQUEST);
        }
        if (possuiPrecoPromocional) {
            if (request.precoPromocional().compareTo(request.preco()) >= 0) {
                throw new RegraNegocioException("O preço promocional precisa ser menor que o preço normal.", HttpStatus.BAD_REQUEST);
            }
            if (!request.promocaoFim().isAfter(request.promocaoInicio())) {
                throw new RegraNegocioException("O fim da promoção deve ser posterior ao início.", HttpStatus.BAD_REQUEST);
            }
        }
    }

    private String normalizarImagemUrl(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String url = valor.trim();
        try {
            URI uri = URI.create(url);
            String esquema = uri.getScheme();
            if (uri.getHost() == null || esquema == null
                || !(esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https"))) {
                throw new IllegalArgumentException("URL inválida");
            }
        } catch (IllegalArgumentException ex) {
            throw new RegraNegocioException("Informe uma URL de imagem válida iniciada por http:// ou https://.", HttpStatus.BAD_REQUEST);
        }
        return url;
    }

    private void atualizarStatusPersistido(Produto produto) {
        produto.setStatus(calcularStatus(produto));
    }

    private StatusProduto calcularStatus(Produto produto) {
        if (produto.getEstoqueAtual() == null || produto.getEstoqueAtual().signum() <= 0) return StatusProduto.ESGOTADO;
        OffsetDateTime agora = OffsetDateTime.now();
        if (produto.getPrecoPromocional() != null && produto.getPromocaoInicio() != null
            && produto.getPromocaoFim() != null && !agora.isBefore(produto.getPromocaoInicio())
            && !agora.isAfter(produto.getPromocaoFim())) return StatusProduto.EM_PROMOCAO;
        if (produto.getEstoqueMinimo() != null && produto.getEstoqueAtual().compareTo(produto.getEstoqueMinimo()) <= 0) {
            return StatusProduto.POUCAS_UNIDADES;
        }
        return StatusProduto.DISPONIVEL;
    }

    private BigDecimal precoAtual(Produto produto) {
        OffsetDateTime agora = OffsetDateTime.now();
        if (produto.getPrecoPromocional() != null && produto.getPromocaoInicio() != null
            && produto.getPromocaoFim() != null && !agora.isBefore(produto.getPromocaoInicio())
            && !agora.isAfter(produto.getPromocaoFim())) return produto.getPrecoPromocional();
        return produto.getPreco();
    }

    private ProdutoResponse toResponse(Produto produto) {
        return new ProdutoResponse(produto.getId(), produto.getNome(), produto.getDescricao(),
            produto.getCategoria() == null ? null : produto.getCategoria().getId(),
            produto.getCategoria() == null ? null : produto.getCategoria().getNome(),
            produto.getPreco(), produto.getPrecoPromocional(), precoAtual(produto),
            produto.getPromocaoInicio(), produto.getPromocaoFim(), produto.getEstoqueAtual(),
            produto.getEstoqueMinimo(), produto.getUnidadeMedida(), produto.getImagemUrl(),
            calcularStatus(produto).name(), produto.getAtivo());
    }

    private void registrarMovimentacao(Produto produto, Long funcionarioId, TipoMovimentacaoEstoque tipo,
        BigDecimal quantidade, BigDecimal saldoAnterior, BigDecimal saldoPosterior, String observacao) {
        if (funcionarioId == null) {
            throw new RegraNegocioException("Não foi possível identificar o funcionário responsável pela movimentação.", HttpStatus.UNAUTHORIZED);
        }
        Funcionario funcionario = funcionarios.findById(funcionarioId).orElseThrow(() ->
            new RegraNegocioException("Funcionário responsável não encontrado. Faça login novamente.", HttpStatus.UNAUTHORIZED));
        MovimentacaoEstoque movimentacao = new MovimentacaoEstoque();
        movimentacao.setProduto(produto);
        movimentacao.setFuncionario(funcionario);
        movimentacao.setTipo(tipo);
        movimentacao.setQuantidade(quantidade);
        movimentacao.setSaldoAnterior(saldoAnterior);
        movimentacao.setSaldoPosterior(saldoPosterior);
        movimentacao.setObservacao(observacao == null || observacao.isBlank() ? null : observacao.trim());
        movimentacoes.save(movimentacao);
    }
}
