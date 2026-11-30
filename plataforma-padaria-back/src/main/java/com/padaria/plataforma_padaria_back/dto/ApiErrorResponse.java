package com.padaria.plataforma_padaria_back.dto;

import java.time.OffsetDateTime;
import java.util.Map;

public record ApiErrorResponse(String mensagem, OffsetDateTime timestamp, Map<String, String> campos) {}
