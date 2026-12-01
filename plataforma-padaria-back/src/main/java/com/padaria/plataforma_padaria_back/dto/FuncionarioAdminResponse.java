package com.padaria.plataforma_padaria_back.dto;

import java.time.OffsetDateTime;

public record FuncionarioAdminResponse(
    Long id,
    String nome,
    String usuario,
    String telefone,
    boolean ativo,
    boolean administrador,
    OffsetDateTime criadoEm
) {}
