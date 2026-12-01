package com.padaria.plataforma_padaria_back.dto;

import java.time.LocalTime;

public record TurnoDisponibilidadeResponse(
    String turno,
    LocalTime horaInicio,
    LocalTime horaFim,
    Integer limiteEncomendas,
    long pedidosReservados,
    long vagasDisponiveis,
    boolean disponivel,
    String motivoIndisponibilidade
) {}
