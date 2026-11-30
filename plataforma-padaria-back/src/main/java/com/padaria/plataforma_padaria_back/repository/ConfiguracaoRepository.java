package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Configuracao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracaoRepository extends JpaRepository<Configuracao, Short> {
}
