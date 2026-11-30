package com.padaria.plataforma_padaria_back.model;

import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

@Entity
@Table(name = "config_turno")
public class ConfigTurno {
    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "turno", nullable = false, length = 10)
    private TurnoEncomenda turno;

    @NotNull
    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @NotNull
    @Column(name = "hora_fim", nullable = false)
    private LocalTime horaFim;

    @NotNull
    @Min(1)
    @Column(name = "limite_encomendas", nullable = false)
    private Integer limiteEncomendas;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo = true;

    public TurnoEncomenda getTurno() { return turno; }
    public void setTurno(TurnoEncomenda turno) { this.turno = turno; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFim() { return horaFim; }
    public void setHoraFim(LocalTime horaFim) { this.horaFim = horaFim; }
    public Integer getLimiteEncomendas() { return limiteEncomendas; }
    public void setLimiteEncomendas(Integer limiteEncomendas) { this.limiteEncomendas = limiteEncomendas; }
    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}
