package com.padaria.plataforma_padaria_back.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Entity
@Table(name = "item_solicitacao_pedido", uniqueConstraints =
    @UniqueConstraint(name = "uk_item_solicitacao_produto", columnNames = {"solicitacao_id", "produto_id"}))
public class ItemSolicitacaoPedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private SolicitacaoPedido solicitacao;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @NotBlank
    @Column(name = "nome_produto", nullable = false, length = 120)
    private String nomeProduto;

    @NotNull
    @DecimalMin("0.001")
    @Column(name = "quantidade", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public SolicitacaoPedido getSolicitacao() { return solicitacao; }
    public void setSolicitacao(SolicitacaoPedido solicitacao) { this.solicitacao = solicitacao; }
    public Produto getProduto() { return produto; }
    public void setProduto(Produto produto) { this.produto = produto; }
    public String getNomeProduto() { return nomeProduto; }
    public void setNomeProduto(String nomeProduto) { this.nomeProduto = nomeProduto; }
    public BigDecimal getQuantidade() { return quantidade; }
    public void setQuantidade(BigDecimal quantidade) { this.quantidade = quantidade; }
}
