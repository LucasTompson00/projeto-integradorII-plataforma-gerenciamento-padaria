package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.CategoriaProduto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CategoriaProdutoRepository extends JpaRepository<CategoriaProduto, Long> {
    Optional<CategoriaProduto> findByNomeIgnoreCase(String nome);
}
