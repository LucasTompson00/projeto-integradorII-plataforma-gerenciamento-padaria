package com.padaria.plataforma_padaria_back.model;

import com.padaria.plataforma_padaria_back.model.enums.StatusSolicitacaoPedido;
import com.padaria.plataforma_padaria_back.model.enums.TipoSolicitacaoPedido;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "solicitacao_pedido")
public class SolicitacaoPedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "funcionario_id")
    private Funcionario funcionario;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 16)
    private TipoSolicitacaoPedido tipo;

    @NotBlank
    @Column(name = "mensagem", nullable = false, columnDefinition = "text")
    private String mensagem;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 12)
    private StatusSolicitacaoPedido status = StatusSolicitacaoPedido.PENDENTE;

    @Column(name = "resposta", columnDefinition = "text")
    private String resposta;

    @NotNull
    @Column(name = "criada_em", nullable = false, updatable = false)
    private OffsetDateTime criadaEm;

    @Column(name = "respondida_em")
    private OffsetDateTime respondidaEm;

    @OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemSolicitacaoPedido> itens = new ArrayList<>();

    @PrePersist
    protected void prePersist() {
        if (criadaEm == null) criadaEm = OffsetDateTime.now(ZoneOffset.UTC);
        if (status == null) status = StatusSolicitacaoPedido.PENDENTE;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public Funcionario getFuncionario() { return funcionario; }
    public void setFuncionario(Funcionario funcionario) { this.funcionario = funcionario; }
    public TipoSolicitacaoPedido getTipo() { return tipo; }
    public void setTipo(TipoSolicitacaoPedido tipo) { this.tipo = tipo; }
    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }
    public StatusSolicitacaoPedido getStatus() { return status; }
    public void setStatus(StatusSolicitacaoPedido status) { this.status = status; }
    public String getResposta() { return resposta; }
    public void setResposta(String resposta) { this.resposta = resposta; }
    public OffsetDateTime getCriadaEm() { return criadaEm; }
    public void setCriadaEm(OffsetDateTime criadaEm) { this.criadaEm = criadaEm; }
    public OffsetDateTime getRespondidaEm() { return respondidaEm; }
    public void setRespondidaEm(OffsetDateTime respondidaEm) { this.respondidaEm = respondidaEm; }
    public List<ItemSolicitacaoPedido> getItens() { return itens; }
    public void setItens(List<ItemSolicitacaoPedido> itens) { this.itens = itens; }
    public void adicionarItem(ItemSolicitacaoPedido item) { itens.add(item); item.setSolicitacao(this); }
}
