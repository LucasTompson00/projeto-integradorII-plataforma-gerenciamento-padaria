package com.padaria.plataforma_padaria_back.model;

import com.padaria.plataforma_padaria_back.model.enums.StatusPedido;
import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedido")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @NotNull
    @Column(name = "data_retirada", nullable = false)
    private LocalDate dataRetirada;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "turno_retirada", nullable = false, length = 10)
    private TurnoEncomenda turnoRetirada;

    @Column(name = "prazo_limite_retirada")
    private OffsetDateTime prazoLimiteRetirada;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private StatusPedido status = StatusPedido.PENDENTE;

    @Column(name = "observacao", columnDefinition = "text")
    private String observacao;

    @NotNull
    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal = BigDecimal.ZERO;

    @Column(name = "recebido_em")
    private OffsetDateTime recebidoEm;

    @Column(name = "concluido_em")
    private OffsetDateTime concluidoEm;

    @Column(name = "retirado_em")
    private OffsetDateTime retiradoEm;

    @Column(name = "cancelado_em")
    private OffsetDateTime canceladoEm;

    @Column(name = "motivo_cancelamento", columnDefinition = "text")
    private String motivoCancelamento;

    @Column(name = "expirado_em")
    private OffsetDateTime expiradoEm;

    @Column(name = "motivo_expiracao", columnDefinition = "text")
    private String motivoExpiracao;

    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPedido> itens = new ArrayList<>();

    @PrePersist
    protected void prePersist() {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        if (criadoEm == null) criadoEm = agora;
        atualizadoEm = agora;
        if (status == null) status = StatusPedido.PENDENTE;
        if (valorTotal == null) valorTotal = BigDecimal.ZERO;
    }

    @PreUpdate
    protected void preUpdate() { atualizadoEm = OffsetDateTime.now(ZoneOffset.UTC); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(OffsetDateTime criadoEm) { this.criadoEm = criadoEm; }
    public LocalDate getDataRetirada() { return dataRetirada; }
    public void setDataRetirada(LocalDate dataRetirada) { this.dataRetirada = dataRetirada; }
    public TurnoEncomenda getTurnoRetirada() { return turnoRetirada; }
    public void setTurnoRetirada(TurnoEncomenda turnoRetirada) { this.turnoRetirada = turnoRetirada; }
    public OffsetDateTime getPrazoLimiteRetirada() { return prazoLimiteRetirada; }
    public void setPrazoLimiteRetirada(OffsetDateTime prazoLimiteRetirada) { this.prazoLimiteRetirada = prazoLimiteRetirada; }
    public StatusPedido getStatus() { return status; }
    public void setStatus(StatusPedido status) { this.status = status; }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }
    public BigDecimal getValorTotal() { return valorTotal; }
    public void setValorTotal(BigDecimal valorTotal) { this.valorTotal = valorTotal; }
    public OffsetDateTime getRecebidoEm() { return recebidoEm; }
    public void setRecebidoEm(OffsetDateTime recebidoEm) { this.recebidoEm = recebidoEm; }
    public OffsetDateTime getConcluidoEm() { return concluidoEm; }
    public void setConcluidoEm(OffsetDateTime concluidoEm) { this.concluidoEm = concluidoEm; }
    public OffsetDateTime getRetiradoEm() { return retiradoEm; }
    public void setRetiradoEm(OffsetDateTime retiradoEm) { this.retiradoEm = retiradoEm; }
    public OffsetDateTime getCanceladoEm() { return canceladoEm; }
    public void setCanceladoEm(OffsetDateTime canceladoEm) { this.canceladoEm = canceladoEm; }
    public String getMotivoCancelamento() { return motivoCancelamento; }
    public void setMotivoCancelamento(String motivoCancelamento) { this.motivoCancelamento = motivoCancelamento; }
    public OffsetDateTime getExpiradoEm() { return expiradoEm; }
    public void setExpiradoEm(OffsetDateTime expiradoEm) { this.expiradoEm = expiradoEm; }
    public String getMotivoExpiracao() { return motivoExpiracao; }
    public void setMotivoExpiracao(String motivoExpiracao) { this.motivoExpiracao = motivoExpiracao; }
    public OffsetDateTime getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(OffsetDateTime atualizadoEm) { this.atualizadoEm = atualizadoEm; }
    public List<ItemPedido> getItens() { return itens; }
    public void setItens(List<ItemPedido> itens) { this.itens = itens; }
    public void adicionarItem(ItemPedido item) { itens.add(item); item.setPedido(this); }
}
