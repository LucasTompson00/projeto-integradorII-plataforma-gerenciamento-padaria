package com.padaria.plataforma_padaria_back.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(@NotBlank @Size(max = 80) String nome, String descricao, Boolean ativo) {}
