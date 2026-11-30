package com.padaria.plataforma_padaria_back.model;

import com.padaria.plataforma_padaria_back.model.enums.StatusProduto;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "produto")
public class Produto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private CategoriaProduto categoria;

    @NotBlank
    @Size(max = 120)
    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "descricao", columnDefinition = "text")
    private String descricao;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "preco", nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "preco_promocional", precision = 12, scale = 2)
    private BigDecimal precoPromocional;

    @Column(name = "promocao_inicio")
    private OffsetDateTime promocaoInicio;

    @Column(name = "promocao_fim")
    private OffsetDateTime promocaoFim;

    @NotNull
    @Column(name = "estoque_atual", nullable = false, precision = 12, scale = 3)
    private BigDecimal estoqueAtual = BigDecimal.ZERO;

    @NotNull
    @Column(name = "estoque_minimo", nullable = false, precision = 12, scale = 3)
    private BigDecimal estoqueMinimo = BigDecimal.ZERO;

    @NotBlank
    @Size(max = 15)
    @Column(name = "unidade_medida", nullable = false, length = 15)
    private String unidadeMedida = "UNIDADE";

    @Column(name = "imagem_url", columnDefinition = "text")
    private String imagemUrl;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status_produto", nullable = false, length = 24)
    private StatusProduto status = StatusProduto.DISPONIVEL;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @PrePersist
    protected void prePersist() {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        if (criadoEm == null) criadoEm = agora;
        atualizadoEm = agora;
        if (estoqueAtual == null) estoqueAtual = BigDecimal.ZERO;
        if (estoqueMinimo == null) estoqueMinimo = BigDecimal.ZERO;
        if (unidadeMedida == null) unidadeMedida = "UNIDADE";
        if (status == null) status = StatusProduto.DISPONIVEL;
        if (ativo == null) ativo = true;
    }

    @PreUpdate
    protected void preUpdate() { atualizadoEm = OffsetDateTime.now(ZoneOffset.UTC); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CategoriaProduto getCategoria() { return categoria; }
    public void setCategoria(CategoriaProduto categoria) { this.categoria = categoria; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public BigDecimal getPreco() { return preco; }
    public void setPreco(BigDecimal preco) { this.preco = preco; }
    public BigDecimal getPrecoPromocional() { return precoPromocional; }
    public void setPrecoPromocional(BigDecimal precoPromocional) { this.precoPromocional = precoPromocional; }
    public OffsetDateTime getPromocaoInicio() { return promocaoInicio; }
    public void setPromocaoInicio(OffsetDateTime promocaoInicio) { this.promocaoInicio = promocaoInicio; }
    public OffsetDateTime getPromocaoFim() { return promocaoFim; }
    public void setPromocaoFim(OffsetDateTime promocaoFim) { this.promocaoFim = promocaoFim; }
    public BigDecimal getEstoqueAtual() { return estoqueAtual; }
    public void setEstoqueAtual(BigDecimal estoqueAtual) { this.estoqueAtual = estoqueAtual; }
    public BigDecimal getEstoqueMinimo() { return estoqueMinimo; }
    public void setEstoqueMinimo(BigDecimal estoqueMinimo) { this.estoqueMinimo = estoqueMinimo; }
    public String getUnidadeMedida() { return unidadeMedida; }
    public void setUnidadeMedida(String unidadeMedida) { this.unidadeMedida = unidadeMedida; }
    public String getImagemUrl() { return imagemUrl; }
    public void setImagemUrl(String imagemUrl) { this.imagemUrl = imagemUrl; }
    public StatusProduto getStatus() { return status; }
    public void setStatus(StatusProduto status) { this.status = status; }
    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(OffsetDateTime criadoEm) { this.criadoEm = criadoEm; }
    public OffsetDateTime getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(OffsetDateTime atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
