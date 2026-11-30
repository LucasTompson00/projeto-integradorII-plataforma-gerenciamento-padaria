package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.MovimentacaoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {
    List<MovimentacaoEstoque> findAllByProdutoIdOrderByCriadaEmDesc(Long produtoId);
}
