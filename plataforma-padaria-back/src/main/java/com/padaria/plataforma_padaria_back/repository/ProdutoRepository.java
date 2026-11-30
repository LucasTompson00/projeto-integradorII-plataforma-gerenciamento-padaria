package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Produto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    List<Produto> findAllByAtivoTrueOrderByNomeAsc();
    List<Produto> findAllByCategoriaIdAndAtivoTrueOrderByNomeAsc(Long categoriaId);
}
