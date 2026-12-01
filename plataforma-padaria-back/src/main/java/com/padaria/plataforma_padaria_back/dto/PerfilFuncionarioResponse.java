package com.padaria.plataforma_padaria_back.dto;

public record PerfilFuncionarioResponse(
    Long id,
    String nome,
    String usuario,
    String telefone,
    String tipo
) {}
