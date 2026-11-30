package com.padaria.plataforma_padaria_back.dto.auth;

public record AuthResponse(
    String token,
    String tipoToken,
    long expiraEmSegundos,
    UsuarioAutenticadoResponse usuario
) {}
