package com.padaria.plataforma_padaria_back.model;

import com.padaria.plataforma_padaria_back.model.enums.DestinatarioNotificacao;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "notificacao")
public class Notificacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "destinatario", nullable = false, length = 10)
    private DestinatarioNotificacao destinatario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @NotBlank
    @Column(name = "mensagem", nullable = false, columnDefinition = "text")
    private String mensagem;

    @NotNull
    @Column(name = "criada_em", nullable = false, updatable = false)
    private OffsetDateTime criadaEm;

    @Column(name = "enviada_em")
    private OffsetDateTime enviadaEm;

    @Column(name = "lida_em")
    private OffsetDateTime lidaEm;

    @PrePersist
    protected void prePersist() { if (criadaEm == null) criadaEm = OffsetDateTime.now(ZoneOffset.UTC); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public DestinatarioNotificacao getDestinatario() { return destinatario; }
    public void setDestinatario(DestinatarioNotificacao destinatario) { this.destinatario = destinatario; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }
    public OffsetDateTime getCriadaEm() { return criadaEm; }
    public void setCriadaEm(OffsetDateTime criadaEm) { this.criadaEm = criadaEm; }
    public OffsetDateTime getEnviadaEm() { return enviadaEm; }
    public void setEnviadaEm(OffsetDateTime enviadaEm) { this.enviadaEm = enviadaEm; }
    public OffsetDateTime getLidaEm() { return lidaEm; }
    public void setLidaEm(OffsetDateTime lidaEm) { this.lidaEm = lidaEm; }
}
