package com.padaria.plataforma_padaria_back.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "configuracao")
public class Configuracao {
    @Id
    @Column(name = "id", nullable = false)
    private Short id = 1;

    @NotNull
    @Min(0)
    @Column(name = "antecedencia_minima_min", nullable = false)
    private Integer antecedenciaMinimaMin = 90;

    @NotNull
    @Min(1)
    @Column(name = "tolerancia_retirada_min", nullable = false)
    private Integer toleranciaRetiradaMin = 60;

    @NotBlank
    @Column(name = "fuso_horario", nullable = false, length = 60)
    private String fusoHorario = "America/Sao_Paulo";

    public Short getId() { return id; }
    public void setId(Short id) { this.id = id; }
    public Integer getAntecedenciaMinimaMin() { return antecedenciaMinimaMin; }
    public void setAntecedenciaMinimaMin(Integer value) { this.antecedenciaMinimaMin = value; }
    public Integer getToleranciaRetiradaMin() { return toleranciaRetiradaMin; }
    public void setToleranciaRetiradaMin(Integer value) { this.toleranciaRetiradaMin = value; }
    public String getFusoHorario() { return fusoHorario; }
    public void setFusoHorario(String fusoHorario) { this.fusoHorario = fusoHorario; }
}
