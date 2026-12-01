package com.padaria.plataforma_padaria_back.dto.auth;

public record UsuarioAutenticadoResponse(
    Long id,
    String nome,
    String email,
    String usuario,
    String telefone,
    String tipo,
    boolean administrador
) {}
