package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.MovimentacaoEstoque;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {
    List<MovimentacaoEstoque> findAllByProdutoIdOrderByCriadaEmDesc(Long produtoId);
    List<MovimentacaoEstoque> findTop100ByOrderByCriadaEmDesc();
}
